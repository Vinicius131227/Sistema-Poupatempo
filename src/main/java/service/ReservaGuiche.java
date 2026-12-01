package service;

import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpSession;
import javax.servlet.http.HttpSessionBindingEvent;
import javax.servlet.http.HttpSessionBindingListener;

public class ReservaGuiche implements HttpSessionBindingListener {
    private static final String ATRIBUTO = "reservaGuiche";

    // Todos os atendentes deste Tomcat consultam o mesmo mapa.
    private static final Map<Integer, ReservaGuiche> reservas = new HashMap<>();

    private final int guicheId;

    private ReservaGuiche(int guicheId) {
        this.guicheId = guicheId;
    }

    public static synchronized boolean reservar(HttpSession sessao, int guicheId) {
        ReservaGuiche atual = (ReservaGuiche) sessao.getAttribute(ATRIBUTO);
        ReservaGuiche existente = reservas.get(guicheId);

        // Se o guichê já pertence a outra sessão, preserva a reserva atual.
        if (existente != null && existente != atual) {
            return false;
        }

        if (atual != null && atual.guicheId == guicheId) {
            return true;
        }

        ReservaGuiche nova = new ReservaGuiche(guicheId);
        // Ao substituir a reserva, a sessão libera o guichê anterior.
        sessao.setAttribute(ATRIBUTO, nova);
        reservas.put(guicheId, nova);
        return true;
    }

    public static synchronized boolean pertenceASessao(HttpSession sessao, int guicheId) {
        if (sessao == null) {
            return false;
        }

        ReservaGuiche atual = (ReservaGuiche) sessao.getAttribute(ATRIBUTO);
        return atual != null && reservas.get(guicheId) == atual;
    }

    @Override
    public void valueBound(HttpSessionBindingEvent evento) {
        // A reserva é registrada pelo método reservar.
    }

    @Override
    public void valueUnbound(HttpSessionBindingEvent evento) {
        // O Tomcat chama este método ao trocar a reserva ou expirar a sessão.
        synchronized (ReservaGuiche.class) {
            reservas.remove(guicheId, this);
        }
    }
}