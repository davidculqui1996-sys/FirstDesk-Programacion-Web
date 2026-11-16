package com.firstdesk.activos_api.repository;

import com.firstdesk.activos_api.model.Activo;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class ActivoRepository {
    
    private final Map<Long, Activo> databaseMap = new HashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    public Activo guardar(Activo activo) {
        if (activo.getId() == null) {
            activo.setId(idGenerator.getAndIncrement());
        }
        databaseMap.put(activo.getId(), activo);
        return activo;
    }

    public List<Activo> obtenerTodos() {
        return new ArrayList<>(databaseMap.values());
    }

    public void eliminar(Long id) {
        databaseMap.remove(id);
    }
}