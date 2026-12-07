
package com.example.PortoesDoCeu.model;

import java.util.UUID;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import com.example.PortoesDoCeu.model.enums.TipoCirurgia;
import com.example.PortoesDoCeu.exception.ProfissionalIncompativelException;

@Entity
@DiscriminatorValue("CIRURGIAO")
public class Cirurgiao extends Profissional {

    @Enumerated(EnumType.STRING)
    private TipoCirurgia areaCirurgica;

    protected Cirurgiao() {
        super();
    }

    public Cirurgiao(
            String registro,
            String nome,
            String telefone,
            String email,
            UUID agendaId,
            TipoCirurgia areaCirurgica) {

        super(registro, nome, telefone, email, agendaId);

        if (areaCirurgica == null) {
            throw new IllegalArgumentException(
                    "A área cirúrgica é obrigatória."
            );
        }

        this.areaCirurgica = areaCirurgica;
    }

    public TipoCirurgia getAreaCirurgica() {
        return areaCirurgica;
    }

    public void setAreaCirurgica(TipoCirurgia areaCirurgica) {
        if (areaCirurgica == null) {
            throw new IllegalArgumentException(
                    "A área cirúrgica é obrigatória."
            );
        }

        this.areaCirurgica = areaCirurgica;
    }

    public void verificarHabilitacao(TipoCirurgia tipoCirurgia) {
        if (tipoCirurgia == null || !this.areaCirurgica.equals(tipoCirurgia)) {
            throw new ProfissionalIncompativelException(
                    "O cirurgião não possui habilitação para realizar este procedimento."
            );
        }
    }
}
