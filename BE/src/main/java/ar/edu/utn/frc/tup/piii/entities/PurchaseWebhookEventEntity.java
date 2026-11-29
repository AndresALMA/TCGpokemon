package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * Dedup record for POST /integration/purchases (Canal E). A transactionId already present
 * here means the purchase was already mirrored — coins and cards must not be applied twice.
 */
@Entity
@Table(name = "purchase_webhook_events")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseWebhookEventEntity {

    @Id
    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "processed_at")
    private OffsetDateTime processedAt;
}
