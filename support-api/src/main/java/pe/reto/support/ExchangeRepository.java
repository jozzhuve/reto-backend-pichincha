package pe.reto.support;

import io.r2dbc.spi.Row;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import pe.reto.common.Contracts.ConversionView;
import pe.reto.common.Contracts.RateView;
import reactor.core.publisher.Mono;

/** R2DBC adapter; all statements use bound parameters and no blocking database calls. */
@Repository
public class ExchangeRepository implements ExchangePort {
    private static final String SOURCE = "source";
    private static final String TARGET = "target";
    private static final String ACTOR = "actor";
    private static final String RATE = "rate";
    private static final String AT = "at";
    private static final String SOURCE_COLUMN = "source_currency";
    private static final String TARGET_COLUMN = "target_currency";
    private final DatabaseClient db;

    /** Injects the reactive database client. */
    public ExchangeRepository(DatabaseClient db) {
        this.db = db;
    }

    /** Looks up the directed pair. */
    @Override
    public Mono<RateView> findRate(String source, String target) {
        return db.sql("SELECT * FROM exchange_rates WHERE source_currency=:source AND target_currency=:target")
                .bind(SOURCE, source).bind(TARGET, target).map((row, metadata) -> rate(row)).one();
    }

    /** Inserts a rate; the composite key protects against concurrent duplicate requests. */
    @Override
    public Mono<RateView> insertRate(RateView rate) {
        return bindRate(db.sql("""
                INSERT INTO exchange_rates(source_currency,target_currency,rate,updated_by,updated_at)
                VALUES(:source,:target,:rate,:actor,:at)
                """), rate).fetch().rowsUpdated().thenReturn(rate);
    }

    /** Updates a rate and its audit; never creates an absent pair. */
    @Override
    public Mono<RateView> updateRate(RateView rate) {
        return bindRate(db.sql("""
                UPDATE exchange_rates SET rate=:rate,updated_by=:actor,updated_at=:at
                WHERE source_currency=:source AND target_currency=:target
                """), rate).fetch().rowsUpdated().flatMap(count -> count == 1 ? Mono.just(rate) : Mono.empty());
    }

    /** Inserts a conversion without updating previous records. */
    @Override
    public Mono<ConversionView> insertConversion(ConversionView conversion) {
        return db.sql("""
                INSERT INTO conversions(id,user_id,user_name,requested_by,initial_amount,final_amount,
                source_currency,target_currency,applied_rate,created_at)
                VALUES(:id,:uid,:name,:actor,:amount,:final,:source,:target,:rate,:at)
                """).bind("id", conversion.id().toString()).bind("uid", conversion.userId())
                .bind("name", conversion.userName()).bind(ACTOR, conversion.requestedBy())
                .bind("amount", conversion.amount()).bind("final", conversion.convertedAmount())
                .bind(SOURCE, conversion.sourceCurrency()).bind(TARGET, conversion.targetCurrency())
                .bind(RATE, conversion.exchangeRate()).bind(AT, conversion.createdAt())
                .fetch().rowsUpdated().thenReturn(conversion);
    }

    /** Reads a conversion only when the requesting actor owns it. */
    @Override
    public Mono<ConversionView> findConversion(UUID id, String actor) {
        return db.sql("SELECT * FROM conversions WHERE id=:id AND requested_by=:actor")
                .bind("id", id.toString()).bind(ACTOR, actor).map((row, metadata) -> conversion(row)).one();
    }

    /** Maps the persisted rate snapshot. */
    private RateView rate(Row row) {
        return new RateView(row.get(SOURCE_COLUMN, String.class), row.get(TARGET_COLUMN, String.class),
                row.get(RATE, BigDecimal.class), row.get("updated_by", String.class),
                row.get("updated_at", OffsetDateTime.class));
    }

    /** Maps immutable conversion history, preserving the stored monetary values. */
    private ConversionView conversion(Row row) {
        return new ConversionView(UUID.fromString(row.get("id", String.class)), row.get("user_id", Long.class),
                row.get("user_name", String.class), row.get("requested_by", String.class),
                row.get("initial_amount", BigDecimal.class), row.get("final_amount", BigDecimal.class),
                row.get(SOURCE_COLUMN, String.class), row.get(TARGET_COLUMN, String.class),
                row.get("applied_rate", BigDecimal.class), row.get("created_at", OffsetDateTime.class),
                ConversionResult.SUCCESS_CODE, ConversionResult.SUCCESS_MESSAGE);
    }

    /** Binds all rate mutation parameters. */
    private DatabaseClient.GenericExecuteSpec bindRate(DatabaseClient.GenericExecuteSpec statement, RateView rate) {
        return statement.bind(SOURCE, rate.sourceCurrency()).bind(TARGET, rate.targetCurrency())
                .bind(RATE, rate.rate()).bind(ACTOR, rate.updatedBy()).bind(AT, rate.updatedAt());
    }
}
