package com.svir.jee.dao;

import com.svir.jee.db.JpaUtil;
import com.svir.jee.model.Auditoria;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.time.LocalDate;
import java.util.List;

/**
 * Acceso a datos de la bitacora de auditoria con JPA (JPQL y transacciones RESOURCE_LOCAL).
 * Es el unico DAO que usa JPA; los demas usan JDBC. Los errores de JPA llegan como PersistenceException.
 */
public class AuditoriaDAO {

    /** Guarda un evento en su propia transaccion. */
    public Auditoria guardar(Auditoria evento) {
        EntityManager em = JpaUtil.nuevo();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(evento);
            tx.commit();
            return evento;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    /**
     * Eventos mas recientes primero. Todos los filtros son opcionales (null o vacio = sin filtro) y se pasan como
     * parametros nombrados de JPQL, nunca concatenados (sin inyeccion).
     */
    public List<Auditoria> buscar(String texto, String accion, LocalDate desde, LocalDate hasta, int limite) {
        StringBuilder jpql = new StringBuilder("SELECT a FROM Auditoria a WHERE 1 = 1");
        if (texto != null && !texto.isBlank()) {
            jpql.append(" AND (LOWER(a.usuario) LIKE :texto ESCAPE '!' OR LOWER(a.detalle) LIKE :texto ESCAPE '!')");
        }
        if (accion != null && !accion.isBlank()) {
            jpql.append(" AND a.accion = :accion");
        }
        if (desde != null) {
            jpql.append(" AND a.fecha >= :desde");
        }
        if (hasta != null) {
            jpql.append(" AND a.fecha < :hasta");
        }
        jpql.append(" ORDER BY a.fecha DESC, a.id DESC");

        EntityManager em = JpaUtil.nuevo();
        try {
            TypedQuery<Auditoria> q = em.createQuery(jpql.toString(), Auditoria.class);
            if (texto != null && !texto.isBlank()) {
                String seguro = texto.trim().toLowerCase().replace("!", "!!").replace("%", "!%").replace("_", "!_");
                q.setParameter("texto", "%" + seguro + "%");
            }
            if (accion != null && !accion.isBlank()) {
                q.setParameter("accion", accion);
            }
            if (desde != null) {
                q.setParameter("desde", desde.atStartOfDay());
            }
            if (hasta != null) {
                q.setParameter("hasta", hasta.plusDays(1).atStartOfDay());
            }
            return q.setMaxResults(limite).getResultList();
        } finally {
            em.close();
        }
    }

    /** Tipos de evento que existen en la bitacora (para el filtro de la pantalla). */
    public List<String> acciones() {
        EntityManager em = JpaUtil.nuevo();
        try {
            return em.createQuery("SELECT DISTINCT a.accion FROM Auditoria a ORDER BY a.accion", String.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public long contar() {
        EntityManager em = JpaUtil.nuevo();
        try {
            return em.createQuery("SELECT COUNT(a) FROM Auditoria a", Long.class).getSingleResult();
        } finally {
            em.close();
        }
    }

    /** Borra un evento por id (solo se usa en las pruebas para limpiar lo que ellas mismas guardaron). */
    public void eliminar(Long id) {
        EntityManager em = JpaUtil.nuevo();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Auditoria a = em.find(Auditoria.class, id);
            if (a != null) {
                em.remove(a);
            }
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}
