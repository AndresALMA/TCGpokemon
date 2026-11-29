package ar.edu.utn.frc.tup.piii.clients;

import lombok.Data;
import java.util.List;

@Data
public class PokemonTCGResponse {
    private List<ExternalCardDTO> data;
    private Integer page;
    private Integer pageSize;
    private Integer count;
    private Integer totalCount;
}
