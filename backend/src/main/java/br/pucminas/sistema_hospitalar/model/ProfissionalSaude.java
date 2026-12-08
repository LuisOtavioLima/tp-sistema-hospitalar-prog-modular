package br.pucminas.sistema_hospitalar.model;

@jakarta.persistence.Entity
@jakarta.persistence.Table(name = "profissionais")
@jakarta.persistence.Inheritance(strategy = jakarta.persistence.InheritanceType.SINGLE_TABLE)
@jakarta.persistence.DiscriminatorColumn(name = "tipo_profissional")
public abstract class ProfissionalSaude {
    
    @jakarta.persistence.Id
    @jakarta.persistence.GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String registroProfissional;
    private String telefone;
    private String email;

    // o enunciado pede especialidade para todo profissional: no especialista ela é obrigatória
    // e define quais consultas especializadas ele atende; nos outros fica um valor padrão
    // (ex.: "Clínica geral"). Fica numa coluna só, porque todos estão na mesma tabela.
    private String especialidade;

    public ProfissionalSaude() {
    }

    public ProfissionalSaude(Long id, String nome, String registroProfissional, String telefone, String email) {
        this.id = id;
        this.nome = nome;
        this.registroProfissional = registroProfissional;
        this.telefone = telefone;
        this.email = email;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getRegistroProfissional() { return registroProfissional; }
    public void setRegistroProfissional(String registroProfissional) { this.registroProfissional = registroProfissional; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getEspecialidade() { return especialidade; }
    public void setEspecialidade(String especialidade) { this.especialidade = especialidade; }

    // tipo do profissional no JSON ("CLINICO_GERAL", "ESPECIALISTA" ou "CIRURGIAO"),
    // para o front-end não precisar adivinhar pela lista de campos; cada filha sobrescreve
    public String getTipo() { return "PROFISSIONAL_DE_SAUDE"; }

    // compatibilidade entre profissional e especialidade: só quem tem especialidade
    // (MedicoEspecialista) pode atender, e precisa ser a mesma, sem diferenciar maiúsculas
    public boolean atendeEspecialidade(String especialidade) {
        return this instanceof PossuiEspecialidade comEspecialidade
                && especialidade != null
                && especialidade.equalsIgnoreCase(comEspecialidade.getEspecialidade());
    }
}
