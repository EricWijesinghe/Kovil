package com.kovil.shared.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

class IdempotencyRepositoryTest {

  private static final long PRINCIPAL = 7L;
  private static final String KEY = "scoped-key";

  private JdbcClient jdbc;
  private JdbcClient.StatementSpec spec;
  private IdempotencyRepository repository;

  @BeforeEach
  void setUp() {
    jdbc = mock(JdbcClient.class);
    spec = mock(JdbcClient.StatementSpec.class, RETURNS_SELF);
    when(jdbc.sql(anyString())).thenReturn(spec);
    when(spec.update()).thenReturn(1);
    repository = new IdempotencyRepository(jdbc);
  }

  @Test
  void tryStartInsertsClaimAfterPurgingExpiredRowForSameKey() {
    boolean claimed = repository.tryStart(PRINCIPAL, KEY, "hash-1");

    assertThat(claimed).isTrue();
    List<String> statements = capturedSql(2);
    assertThat(statements.get(0))
        .contains("DELETE FROM idempotency_key")
        .contains("expires_at < now()");
    assertThat(statements.get(1))
        .contains("INSERT INTO idempotency_key")
        .contains("'IN_PROGRESS'")
        .contains("ON CONFLICT DO NOTHING");
    verify(spec, times(2)).param("p", PRINCIPAL);
    verify(spec, times(2)).param("k", KEY);
    verify(spec).param("h", "hash-1");
    verify(spec).param("days", IdempotencyRepository.RETENTION_DAYS);
  }

  @Test
  void tryStartReturnsFalseWhenLiveRowAlreadyExists() {
    when(spec.update()).thenReturn(0);

    assertThat(repository.tryStart(PRINCIPAL, KEY, "hash-1")).isFalse();
  }

  @Test
  void findMapsStoredRowIncludingDoneResponse() throws SQLException {
    IdempotencyRepository.Row row =
        new IdempotencyRepository.Row("hash-1", "DONE", 201, "{\"id\":1}");
    stubQuery(Optional.of(row));

    Optional<IdempotencyRepository.Row> found = repository.find(PRINCIPAL, KEY);

    assertThat(found).contains(row);
    verify(spec).param("p", PRINCIPAL);
    verify(spec).param("k", KEY);
  }

  @Test
  void rowMapperReadsNullResponseStatusForInProgressClaim() throws SQLException {
    stubQuery(Optional.empty());
    repository.find(PRINCIPAL, KEY);
    RowMapper<IdempotencyRepository.Row> mapper = capturedMapper();
    ResultSet rs = mock(ResultSet.class);
    when(rs.getString("request_hash")).thenReturn("hash-1");
    when(rs.getString("status")).thenReturn("IN_PROGRESS");
    when(rs.getObject("response_status")).thenReturn(null);
    when(rs.getString("response_body")).thenReturn(null);

    IdempotencyRepository.Row row = mapper.mapRow(rs, 0);

    assertThat(row).isEqualTo(new IdempotencyRepository.Row("hash-1", "IN_PROGRESS", null, null));
  }

  @Test
  void rowMapperReadsIntegerResponseStatusForDoneClaim() throws SQLException {
    stubQuery(Optional.empty());
    repository.find(PRINCIPAL, KEY);
    RowMapper<IdempotencyRepository.Row> mapper = capturedMapper();
    ResultSet rs = mock(ResultSet.class);
    when(rs.getString("request_hash")).thenReturn("hash-1");
    when(rs.getString("status")).thenReturn("DONE");
    when(rs.getObject("response_status")).thenReturn(200);
    when(rs.getInt("response_status")).thenReturn(200);
    when(rs.getString("response_body")).thenReturn("{}");

    IdempotencyRepository.Row row = mapper.mapRow(rs, 0);

    assertThat(row).isEqualTo(new IdempotencyRepository.Row("hash-1", "DONE", 200, "{}"));
  }

  @Test
  void findReturnsEmptyWhenNoRowExists() {
    stubQuery(Optional.empty());

    assertThat(repository.find(PRINCIPAL, KEY)).isEmpty();
  }

  @Test
  void completeStoresStatusAndBodyOfFinishedRequest() {
    repository.complete(PRINCIPAL, KEY, new StoredResponse(201, "{\"id\":1}"));

    assertThat(capturedSql(1).get(0))
        .contains("SET status = 'DONE'")
        .contains("response_status = :s");
    verify(spec).param("s", 201);
    verify(spec).param("b", "{\"id\":1}");
    verify(spec).param("p", PRINCIPAL);
    verify(spec).param("k", KEY);
    verify(spec).update();
  }

  @Test
  void releaseOnlyDeletesInProgressClaimsSoDoneReplaysSurvive() {
    repository.release(PRINCIPAL, KEY);

    assertThat(capturedSql(1).get(0))
        .contains("DELETE FROM idempotency_key")
        .contains("status = 'IN_PROGRESS'");
    verify(spec).param("p", PRINCIPAL);
    verify(spec).param("k", KEY);
  }

  @Test
  void deleteExpiredReturnsNumberOfPurgedRows() {
    when(spec.update()).thenReturn(3);

    assertThat(repository.deleteExpired()).isEqualTo(3);
    assertThat(capturedSql(1).get(0))
        .isEqualTo("DELETE FROM idempotency_key WHERE expires_at < now()");
  }

  private List<String> capturedSql(int calls) {
    ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
    verify(jdbc, times(calls)).sql(captor.capture());
    return captor.getAllValues();
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private void stubQuery(Optional<IdempotencyRepository.Row> result) {
    JdbcClient.MappedQuerySpec<IdempotencyRepository.Row> query =
        mock(JdbcClient.MappedQuerySpec.class);
    doReturn(query).when(spec).query(any(RowMapper.class));
    when(query.optional()).thenReturn(result);
  }

  @SuppressWarnings("unchecked")
  private RowMapper<IdempotencyRepository.Row> capturedMapper() {
    ArgumentCaptor<RowMapper<IdempotencyRepository.Row>> captor =
        ArgumentCaptor.forClass(RowMapper.class);
    verify(spec).query(captor.capture());
    return captor.getValue();
  }
}
