package ar.edu.utn.frc.tup.piii.models;

import lombok.Data;

@Data
public class SupportedSet {
    private String id;
    private String name;
    private String series;
    private Integer printedTotal;
    private Integer total;
    private String releaseDate;
    private String logoUrl;
    private String symbolUrl;
    private Long cachedCards;
    private String syncStatus;
    private String playabilityStatus;
}
