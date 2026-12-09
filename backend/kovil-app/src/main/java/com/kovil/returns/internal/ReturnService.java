package com.kovil.returns.internal;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.RefundAccount;
import com.kovil.payment.api.RefundAccountCodec;
import com.kovil.returns.api.ReturnDtos.CreateReturnRequest;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnHelpRequested;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.seller.api.SellerReturnAddressQuery;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.id.Ids;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Buyer-side return and exchange requests. Ownership is checked on every lookup. */
@Service
public class ReturnService {

  private final ReturnRepository repo;
  private final PaymentApi payments;
  private final FieldCipher cipher;
  private final Clock clock;
  private final MediaApi media;
  private final SellerReturnAddressQuery addresses;
  private final ApplicationEventPublisher events;

  ReturnService(
      ReturnRepository repo,
      PaymentApi payments,
      FieldCipher cipher,
      Clock clock,
      MediaApi media,
      SellerReturnAddressQuery addresses,
      ApplicationEventPublisher events) {
    this.repo = repo;
    this.payments = payments;
    this.cipher = cipher;
    this.clock = clock;
    this.media = media;
    this.addresses = addresses;
    this.events = events;
  }

  @Transactional
  public ReturnView request(long buyerId, UUID orderId, CreateReturnRequest req) {
    ReturnLine line =
        repo.findOwnedLine(buyerId, orderId, req.orderLineId()).orElseThrow(ReturnErrors::notFound);
    ReturnPolicy.requireEligible(line, clock.instant());
    if (req.qty() > line.qty()) {
      throw ReturnErrors.invalid("qty exceeds ordered quantity");
    }
    Long exchangeVariantId = resolveExchange(req, line);
    List<UUID> photos = ReturnPolicy.validPhotos(req.photoMediaIds());
    ReturnPolicy.requirePhotosFor(req.reasonCode(), photos);
    if (!photos.isEmpty()) {
      media.requireReadyOwned(buyerId, MediaPurpose.RETURN, photos);
    }
    byte[] refundAccount = sealRefundAccount(orderId, req);
    UUID id = Ids.newUuidV7();
    insertOrConflict(
        new NewReturn(
            id,
            line,
            buyerId,
            req.kind(),
            req.reasonCode(),
            req.reasonNote(),
            req.qty(),
            exchangeVariantId,
            refundAccount));
    repo.insertPhotos(id, photos);
    return repo.findForBuyer(id, buyerId).map(this::view).orElseThrow(ReturnErrors::notFound);
  }

  @Transactional(readOnly = true)
  public List<ReturnView> listForOrder(long buyerId, UUID orderId) {
    return repo.listForOrderBuyer(orderId, buyerId).stream().map(this::view).toList();
  }

  @Transactional(readOnly = true)
  public ReturnView get(long buyerId, UUID id) {
    return repo.findForBuyer(id, buyerId).map(this::view).orElseThrow(ReturnErrors::notFound);
  }

  /**
   * Asks Kovil to step in on a rejected claim. Starts the 10-business-day escalation timer once.
   */
  @Transactional
  public ReturnView requestHelp(long buyerId, UUID id) {
    ReturnRow row = repo.findForBuyer(id, buyerId).orElseThrow(ReturnErrors::notFound);
    if (row.status() != ReturnStatus.REJECTED) {
      throw ReturnErrors.conflict(
          ReturnErrors.ILLEGAL_TRANSITION, "Kovil help is available only for a rejected return");
    }
    Instant now = clock.instant();
    repo.markHelpRequested(id, now);
    events.publishEvent(new ReturnHelpRequested(id, buyerId, row.sellerId(), now));
    return repo.findForBuyer(id, buyerId).map(this::view).orElseThrow(ReturnErrors::notFound);
  }

  /** The return address is shown only once the seller has approved the return. */
  private ReturnView view(ReturnRow row) {
    String address =
        row.status() == ReturnStatus.APPROVED
            ? addresses.returnAddressOf(row.sellerId()).orElse(null)
            : null;
    return ReturnViews.of(row, address);
  }

  /**
   * A virtual-account RETURN must name the account Toss refunds to. Exchanges and card orders
   * refund nothing to an account, so they store none.
   */
  private byte[] sealRefundAccount(UUID orderId, CreateReturnRequest req) {
    if (req.kind() != ReturnKind.RETURN || !payments.refundAccountRequired(orderId)) {
      return null;
    }
    if (req.refundAccount() == null) {
      throw ReturnErrors.invalid("refundAccount is required for a virtual-account order");
    }
    RefundAccount account = req.refundAccount().toAccount();
    return RefundAccountCodec.seal(cipher, account);
  }

  /** RETURN takes no variant. EXCHANGE needs another size of the same product. */
  private Long resolveExchange(CreateReturnRequest req, ReturnLine line) {
    if (req.kind() == ReturnKind.RETURN) {
      if (req.exchangeSkuId() != null) {
        throw ReturnErrors.invalid("exchangeSkuId is only valid for EXCHANGE");
      }
      return null;
    }
    if (req.exchangeSkuId() == null) {
      throw ReturnErrors.invalid("exchangeSkuId is required for EXCHANGE");
    }
    ReturnRepository.VariantRef variant =
        repo.findVariant(req.exchangeSkuId())
            .orElseThrow(() -> ReturnErrors.invalid("exchange variant unknown"));
    if (variant.productId() != line.productId() || variant.id() == line.skuId()) {
      throw ReturnErrors.invalid("exchange must be another size of the same product");
    }
    return variant.id();
  }

  private void insertOrConflict(NewReturn n) {
    try {
      repo.insert(n);
    } catch (DuplicateKeyException ex) {
      throw ReturnErrors.conflict(
          ReturnErrors.ALREADY_OPEN, "A return is already open for this line");
    }
  }
}
