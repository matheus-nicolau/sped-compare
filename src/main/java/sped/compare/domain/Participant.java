package sped.compare.domain;

public record Participant(String code, String name, String cnpj, String cpf, String ie, String cityCode) {

    public String document() {
        return cnpj != null && !cnpj.isBlank() ? cnpj : (cpf == null ? "" : cpf);
    }
}
