package database;

import dto.SenhaDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import model.Senha;

public class SenhaDao {

    private static final SimpleDateFormat FORMATO_HORA = new SimpleDateFormat("HH:mm:ss");

    public int contarTotalPorServicoHoje(int servicoId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM senha WHERE servico_id = ? AND DATE(dt_emissao) = CURRENT_DATE";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, servicoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public boolean possuiChamadaHoje(int guicheId) throws SQLException {
        String sql = "SELECT 1 FROM senha WHERE guiche_id = ? " +
                     "AND DATE(dt_emissao) = CURRENT_DATE " +
                     "AND DATE(dt_chamada) = CURRENT_DATE LIMIT 1";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, guicheId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int contarAguardandoAFrente(int servicoId, boolean apenasPrioritarias) throws SQLException {
        String sql;
        if (apenasPrioritarias) {
            sql = "SELECT COUNT(*) FROM senha WHERE servico_id = ? AND status = 'AGUARDANDO' " +
                  "AND prioritaria = TRUE AND DATE(dt_emissao) = CURRENT_DATE";
        } else {
            sql = "SELECT COUNT(*) FROM senha WHERE servico_id = ? AND status = 'AGUARDANDO' " +
                  "AND DATE(dt_emissao) = CURRENT_DATE";
        }

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, servicoId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public List<SenhaDTO> listarAguardandoPorGuiche(int guicheId) throws SQLException {
        List<SenhaDTO> lista = new ArrayList<>();
        String sql = "SELECT s.id, s.codigo, srv.nome AS servico_nome, s.prioritaria, " +
                     "s.status, s.rechamadas, s.dt_emissao " +
                     "FROM senha s " +
                     "INNER JOIN servico srv ON s.servico_id = srv.id " +
                     "INNER JOIN guiche_servico gs ON gs.servico_id = s.servico_id " +
                     "WHERE gs.guiche_id = ? AND s.status = 'AGUARDANDO' " +
                     "AND DATE(s.dt_emissao) = CURRENT_DATE " +
                     "ORDER BY s.dt_emissao ASC, s.id ASC";

        long agoraMs = System.currentTimeMillis();

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, guicheId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    SenhaDTO dto = new SenhaDTO();
                    dto.setId(rs.getInt("id"));
                    dto.setCodigo(rs.getString("codigo"));
                    dto.setServicoNome(rs.getString("servico_nome"));
                    dto.setPrioritaria(rs.getBoolean("prioritaria"));
                    dto.setStatus(rs.getString("status"));
                    dto.setRechamadas(rs.getInt("rechamadas"));

                    Timestamp emissao = rs.getTimestamp("dt_emissao");
                    if (emissao != null) {
                        dto.setDtEmissao(FORMATO_HORA.format(emissao));
                        dto.setDtEmissaoEpochMs(emissao.getTime());
                        long esperaSeg = Math.max(0L, (agoraMs - emissao.getTime()) / 1000L);
                        dto.setTempoEsperaSegundos(esperaSeg);
                    }
                    lista.add(dto);
                }
            }
        }
        return lista;
    }

    public SenhaDTO buscarAtivaDoGuiche(int guicheId) throws SQLException {
        String sql = "SELECT s.id, s.codigo, srv.nome AS servico_nome, g.numero AS guiche_numero, " +
                     "s.prioritaria, s.status, s.rechamadas, s.dt_emissao, s.dt_chamada " +
                     "FROM senha s " +
                     "INNER JOIN servico srv ON s.servico_id = srv.id " +
                     "INNER JOIN guiche g ON s.guiche_id = g.id " +
                     "WHERE s.guiche_id = ? AND s.status IN ('CHAMADA', 'EM ATENDIMENTO') " +
                     "AND DATE(s.dt_emissao) = CURRENT_DATE " +
                     "ORDER BY s.dt_chamada DESC LIMIT 1";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, guicheId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearSenhaDTO(rs);
                }
            }
        }
        return null;
    }

    public void inserir(Senha senha) throws SQLException {
        String sql = "INSERT INTO senha (codigo, servico_id, prioritaria, status, rechamadas, dt_emissao) " +
                     "VALUES (?, ?, ?, ?, 0, NOW())";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, senha.getCodigo());
            stmt.setInt(2, senha.getServicoId());
            stmt.setBoolean(3, senha.isPrioritaria());
            stmt.setString(4, senha.getStatus());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    senha.setId(keys.getInt(1));
                }
            }
        }
    }

    public void salvar(Senha senha) throws SQLException {
        inserir(senha);
    }

    public void registrarChamada(int senhaId, int guicheId) throws SQLException {
        String sql = "UPDATE senha SET status = 'CHAMADA', guiche_id = ?, dt_chamada = NOW() " +
                     "WHERE id = ? AND status = 'AGUARDANDO'";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, guicheId);
            stmt.setInt(2, senhaId);
            if (stmt.executeUpdate() == 0) {
                throw new SQLException("A senha já foi chamada por outro guichê.");
            }
        }
    }

    public void rechamar(int senhaId) throws SQLException {
        String sql = "UPDATE senha SET rechamadas = rechamadas + 1, dt_chamada = NOW() " +
                     "WHERE id = ? AND status = 'CHAMADA' AND rechamadas < 2";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, senhaId);
            int linhasAfetadas = stmt.executeUpdate();
            if (linhasAfetadas == 0) {
                throw new SQLException("A senha não está chamada ou já atingiu o limite de duas rechamadas.");
            }
        }
    }

    public void iniciarAtendimento(int senhaId) throws SQLException {
        String sql = "UPDATE senha SET status = 'EM ATENDIMENTO', dt_inicio = NOW() " +
                     "WHERE id = ? AND status = 'CHAMADA'";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, senhaId);
            stmt.executeUpdate();
        }
    }

    public void finalizarAtendimento(int senhaId) throws SQLException {
        String sql = "UPDATE senha SET status = 'FINALIZADA', dt_termino = NOW() " +
                     "WHERE id = ? AND status = 'EM ATENDIMENTO'";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, senhaId);
            stmt.executeUpdate();
        }
    }

    public void marcarAusente(int senhaId) throws SQLException {
        String sql = "UPDATE senha SET status = 'AUSENTE', dt_termino = NOW() " +
                     "WHERE id = ? AND status = 'CHAMADA'";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, senhaId);
            stmt.executeUpdate();
        }
    }

    public SenhaDTO buscarUltimaChamada() throws SQLException {
        String sql = "SELECT s.id, s.codigo, srv.nome AS servico_nome, g.numero AS guiche_numero, " +
                     "s.prioritaria, s.status, s.rechamadas, s.dt_emissao, s.dt_chamada " +
                     "FROM senha s " +
                     "INNER JOIN servico srv ON s.servico_id = srv.id " +
                     "INNER JOIN guiche g ON s.guiche_id = g.id " +
                     "WHERE s.dt_chamada IS NOT NULL AND DATE(s.dt_emissao) = CURRENT_DATE " +
                     "ORDER BY s.dt_chamada DESC LIMIT 1";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                return mapearSenhaDTO(rs);
            }
        }
        return null;
    }

    public List<SenhaDTO> listarUltimasChamadas() throws SQLException {
        List<SenhaDTO> lista = new ArrayList<>();
        String sql = "SELECT s.id, s.codigo, srv.nome AS servico_nome, g.numero AS guiche_numero, " +
                     "s.prioritaria, s.status, s.rechamadas, s.dt_emissao, s.dt_chamada " +
                     "FROM senha s " +
                     "INNER JOIN servico srv ON s.servico_id = srv.id " +
                     "INNER JOIN guiche g ON s.guiche_id = g.id " +
                     "WHERE s.dt_chamada IS NOT NULL AND DATE(s.dt_emissao) = CURRENT_DATE " +
                     "ORDER BY s.dt_chamada DESC LIMIT 5";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearSenhaDTO(rs));
            }
        }
        return lista;
    }

    private SenhaDTO mapearSenhaDTO(ResultSet rs) throws SQLException {
        SenhaDTO dto = new SenhaDTO();
        dto.setId(rs.getInt("id"));
        dto.setCodigo(rs.getString("codigo"));
        dto.setServicoNome(rs.getString("servico_nome"));
        dto.setGuicheNumero(rs.getInt("guiche_numero"));
        dto.setPrioritaria(rs.getBoolean("prioritaria"));
        dto.setStatus(rs.getString("status"));
        dto.setRechamadas(rs.getInt("rechamadas"));

        Timestamp emissao = rs.getTimestamp("dt_emissao");
        if (emissao != null) {
            dto.setDtEmissao(FORMATO_HORA.format(emissao));
            dto.setDtEmissaoEpochMs(emissao.getTime());
        }
        Timestamp chamada = rs.getTimestamp("dt_chamada");
        if (chamada != null) {
            dto.setDtChamada(FORMATO_HORA.format(chamada));
        }
        return dto;
    }
}