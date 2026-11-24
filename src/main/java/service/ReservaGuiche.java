package service;

import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpSession;
import javax.servlet.http.HttpSessionBindingEvent;
import javax.servlet.http.HttpSessionBindingListener;

public class ReservaGuiche {

    private static final String ATRIBUTO_SESSAO = "limpadorReservasGuiche";
    // Expira a reserva após 6s sem acesso caso a aba feche sem conseguir notificar o servidor
    private static final long TEMPO_EXPIRACAO_MS = 6_000L;

    // Guarda sessão HTTP, identificador da aba (sessionStorage) e timestamp do último acesso
    private static class RegistroReserva {
        final String sessionId;
        final String abaId;
        long ultimoAcessoMs;

        RegistroReserva(String sessionId, String abaId) {
            this.sessionId = sessionId;
            this.abaId = abaId;
            this.ultimoAcessoMs = System.currentTimeMillis();
        }
    }

    // Mapa guicheId -> reserva ativa
    private static final Map<Integer, RegistroReserva> reservas = new HashMap<>();

    // Listener ligado à HttpSession para limpar reservas quando a sessão for invalidada/expirar
    private static class LimpadorSessao implements HttpSessionBindingListener {
        private final String sessionId;

        LimpadorSessao(String sessionId) {
            this.sessionId = sessionId;
        }

        @Override
        public void valueBound(HttpSessionBindingEvent event) {
        }

        @Override
        public void valueUnbound(HttpSessionBindingEvent event) {
            removerPorSessao(sessionId);
        }
    }

    // Remove reservas antigas que passaram do tempo limite sem heartbeat/consulta
    private static void limparExpiradas() {
        long agora = System.currentTimeMillis();
        reservas.entrySet().removeIf(entry -> agora - entry.getValue().ultimoAcessoMs > TEMPO_EXPIRACAO_MS);
    }

    // Registra o listener na sessão HTTP uma única vez
    private static void vincularLimpadorSessao(HttpSession sessao) {
        if (sessao != null && sessao.getAttribute(ATRIBUTO_SESSAO) == null) {
            sessao.setAttribute(ATRIBUTO_SESSAO, new LimpadorSessao(sessao.getId()));
        }
    }

    public static synchronized boolean reservar(HttpSession sessao, String abaId, int guicheId) {
        if (sessao == null || abaId == null || abaId.trim().isEmpty()) {
            return false;
        }
        limparExpiradas();
        vincularLimpadorSessao(sessao);

        // Se outra aba já reservou este guichê, nega a reserva
        RegistroReserva existente = reservas.get(guicheId);
        if (existente != null && !existente.abaId.equals(abaId)) {
            return false;
        }

        // Libera qualquer outro guichê que esta mesma aba estivesse ocupando anteriormente
        reservas.entrySet().removeIf(entry -> entry.getValue().abaId.equals(abaId) && entry.getKey() != guicheId);

        // Renova o tempo de acesso ou cria o registro da nova reserva
        if (existente != null) {
            existente.ultimoAcessoMs = System.currentTimeMillis();
        } else {
            reservas.put(guicheId, new RegistroReserva(sessao.getId(), abaId));
        }
        return true;
    }

    // Confirma se a aba ainda é dona do guichê e renova o tempo de atividade
    public static synchronized boolean pertenceAAba(HttpSession sessao, String abaId, int guicheId) {
        if (sessao == null || abaId == null || abaId.trim().isEmpty()) {
            return false;
        }
        limparExpiradas();
        RegistroReserva atual = reservas.get(guicheId);
        if (atual != null && atual.abaId.equals(abaId)) {
            atual.ultimoAcessoMs = System.currentTimeMillis();
            return true;
        }
        return false;
    }

    // Verifica se o guichê está bloqueado por outra aba para exibição na lista de guichês
    public static synchronized boolean estaReservadoPorOutro(int guicheId, String abaId) {
        limparExpiradas();
        RegistroReserva atual = reservas.get(guicheId);
        if (atual == null) {
            return false;
        }
        return abaId == null || !atual.abaId.equals(abaId);
    }

    // Libera explicitamente o guichê quando a aba fecha ou troca de posto
    public static synchronized void liberar(String abaId, int guicheId) {
        if (abaId == null) {
            return;
        }
        RegistroReserva atual = reservas.get(guicheId);
        if (atual != null && atual.abaId.equals(abaId)) {
            reservas.remove(guicheId);
        }
    }

    // Remove todas as reservas ligadas a um sessionId encerrado
    public static synchronized void removerPorSessao(String sessionId) {
        if (sessionId == null) {
            return;
        }
        reservas.entrySet().removeIf(entry -> sessionId.equals(entry.getValue().sessionId));
    }
}