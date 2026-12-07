(function () {
    const URL_INDICADORES = '/api/indicadores';
    const MSG = 'mensagem-home';

    function el(id) {
        return document.getElementById(id);
    }

    function texto(id, valor) {
        const alvo = el(id);

        if (alvo) {
            alvo.textContent = valor == null ? '-' : String(valor);
        }
    }

    function formatarHorario(valor) {
        if (!valor) {
            return '';
        }

        const data = new Date(valor);

        if (isNaN(data.getTime())) {
            return valor;
        }

        const dia = String(data.getDate()).padStart(2, '0');
        const mes = String(data.getMonth() + 1).padStart(2, '0');
        const hora = String(data.getHours()).padStart(2, '0');
        const minuto = String(data.getMinutes()).padStart(2, '0');

        return dia + '/' + mes + ' ' + hora + ':' + minuto;
    }

    function renderizarProximos(lista) {
        const corpo = el('corpo-proximos-atendimentos');
        corpo.innerHTML = '';

        if (!lista || !lista.length) {
            corpo.innerHTML = '<tr><td colspan="3" class="texto-vazio">Nenhum atendimento agendado.</td></tr>';
            return;
        }

        lista.forEach(function (atendimento) {
            const tr = document.createElement('tr');
            tr.innerHTML =
                '<td>' + Api.escapeHtml(formatarHorario(atendimento.horario)) + '</td>' +
                '<td>' + Api.escapeHtml(atendimento.nomePaciente || '') + '</td>' +
                '<td>' + Api.escapeHtml(atendimento.nomeProfissional || '') + '</td>';
            corpo.appendChild(tr);
        });
    }

    async function carregar() {
        try {
            const dados = await Api.get(URL_INDICADORES);

            if (!dados) {
                return;
            }

            texto('indicador-pacientes', dados.pacientes);
            texto('indicador-profissionais', dados.profissionais);
            texto('indicador-atendimentos', dados.atendimentosAgendados);
            texto('indicador-internacoes', dados.internacoesAtivas);
            texto('indicador-quartos', dados.quartosDisponiveis);
            texto('indicador-procedimentos', dados.procedimentosPorStatus
                ? (dados.procedimentosPorStatus.AGENDADO || 0)
                : 0);

            renderizarProximos(dados.proximosAtendimentos);
            Api.limparMensagem(MSG);
        } catch (erro) {
            Api.mostrarMensagem(MSG, erro.message, 'erro');
        }
    }

    document.addEventListener('DOMContentLoaded', carregar);
})();
