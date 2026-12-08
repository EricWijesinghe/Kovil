package com.kovil.order.api;

import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_READ;
import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_WRITE;

import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.internal.SellerOrderService;
import com.kovil.order.internal.SellerShipmentImport;
import com.kovil.order.internal.SellerShipmentImport.ImportReport;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Seller fulfilment. Every call is limited to the caller's own order groups (404 otherwise). */
@RestController
@RequestMapping("/v1/seller/orders")
public class SellerOrderController {

  private static final String READ = "hasAuthority('" + SELLER_ORDER_READ + "')";
  private static final String WRITE = "hasAuthority('" + SELLER_ORDER_WRITE + "')";

  private final SellerOrderService service;
  private final SellerShipmentImport importer;

  public SellerOrderController(SellerOrderService service, SellerShipmentImport importer) {
    this.service = service;
    this.importer = importer;
  }

  @GetMapping
  @PreAuthorize(READ)
  public CursorPage<SellerOrder> list(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.list(Actor.from(authentication).userId(), cursor, limit);
  }

  @PostMapping("/{id}/preparing")
  @PreAuthorize(WRITE)
  public SellerOrder preparing(Authentication authentication, @PathVariable UUID id) {
    return service.markPreparing(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/sold-out")
  @PreAuthorize(WRITE)
  public SellerOrder soldOut(Authentication authentication, @PathVariable UUID id) {
    return service.markSoldOut(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/shipment")
  @PreAuthorize(WRITE)
  public SellerOrder shipped(
      Authentication authentication, @PathVariable UUID id, @RequestBody ShipmentRequest request) {
    return service.markShipped(Actor.from(authentication).userId(), id, request);
  }

  /** Bulk tracking upload (.xlsx). One result per data row; a bad row does not stop the rest. */
  @PostMapping(value = "/shipments/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize(WRITE)
  public ImportReport importShipments(
      Authentication authentication, @RequestParam("file") MultipartFile file) {
    return importer.importSheet(Actor.from(authentication).userId(), bytes(file));
  }

  private static byte[] bytes(MultipartFile file) {
    try {
      return file.getBytes();
    } catch (IOException e) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.IMPORT_INVALID, "file could not be read");
    }
  }

  /** Undo a tracking entry; the service rejects it once the 30-minute window has closed. */
  @DeleteMapping("/{id}/shipment")
  @PreAuthorize(WRITE)
  public SellerOrder undoShipped(Authentication authentication, @PathVariable UUID id) {
    return service.undoShipment(Actor.from(authentication).userId(), id, Instant.now());
  }
}
