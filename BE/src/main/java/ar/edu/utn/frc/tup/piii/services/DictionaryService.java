package ar.edu.utn.frc.tup.piii.services;

import java.util.List;

public interface DictionaryService {
    List<String> getTypes();
    List<String> getSubtypes();
    List<String> getRarities();
}
