package ar.edu.utn.frc.tup.piii.clients;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
public class ExternalCardDTO {
    private String id;
    private String name;
    private String supertype;
    private List<String> subtypes;
    private Integer hp;
    private List<String> types;
    private String evolvesFrom;
    private List<ExternalAttackDTO> attacks;
    private List<String> retreatCost;
    private List<ExternalWeaknessResistanceDTO> weaknesses;
    private List<ExternalWeaknessResistanceDTO> resistances;
    private List<ExternalAbilityDTO> abilities;
    private List<String> rules;
    private String rarity;
    private String artist;
    private SetInfoDTO set;
    private ImagesDTO images;

    @Data
    public static class ExternalAttackDTO {
        private String name;
        private List<String> cost;
        private String convertedEnergyCost;
        private String damage;
        private String text;
    }

    @Data
    public static class ExternalWeaknessResistanceDTO {
        private String type;
        private String value;
    }

    @Data
    public static class ExternalAbilityDTO {
        private String name;
        private String text;
        private String type;
    }

    @Data
    public static class SetInfoDTO {
        private String id;
        private String name;
        private String series;
    }

    @Data
    public static class ImagesDTO {
        private String small;
        private String large;
    }
}
