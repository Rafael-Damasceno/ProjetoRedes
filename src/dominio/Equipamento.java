package dominio;

public class Equipamento implements Comparable<Equipamento> {
    private final String id;        // ex: MAC ou hostname
    private String ip;
    private TipoEquipamento tipo;
    private Status status = Status.ONLINE;
    private String setor;
    private int prioridade;         // menor valor = maior prioridade (usa-se no min-heap)

    public Equipamento(String id) {
        this.id = id;
    }

    public Equipamento(String id, String ip, TipoEquipamento tipo, String setor, int prioridade) {
        this.id = id;
        this.ip = ip;
        this.tipo = tipo;
        this.setor = setor;
        this.prioridade = prioridade;
    }

    public String getId() { return id; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public TipoEquipamento getTipo() { return tipo; }
    public void setTipo(TipoEquipamento tipo) { this.tipo = tipo; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getSetor() { return setor; }
    public void setSetor(String setor) { this.setor = setor; }
    public int getPrioridade() { return prioridade; }
    public void setPrioridade(int prioridade) { this.prioridade = prioridade; }

    @Override
    public int hashCode() {
        return id == null ? 0 : id.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Equipamento other = (Equipamento) obj;
        return id != null ? id.equals(other.id) : other.id == null;
    }

    @Override
    public int compareTo(Equipamento outro) {
        if (outro == null) return 1;
        return Integer.compare(this.prioridade, outro.prioridade);
    }

    @Override
    public String toString() {
        return "Equipamento[id=" + id + ", ip=" + ip + ", tipo=" + tipo
                + ", status=" + status + ", setor=" + setor + ", prioridade=" + prioridade + "]";
    }
}