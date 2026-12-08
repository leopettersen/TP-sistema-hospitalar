(function () {
    const URL_BASE = '/api/procedimentos';
    const MSG = 'mensagem-procedimentos';

    let cirurgioes = [];

    function el(id) {
        return document.getElementById(id);
    }

    function erro(texto) {
        Api.mostrarMensagem(MSG, texto, 'erro');
    }

    function sucesso(texto) {
        Api.mostrarMensagem(MSG, texto, 'sucesso');
    }

    function classeStatus(status) {
        if (status === 'CONCLUIDO') return 'status-ok';
        if (status === 'CANCELADO') return 'status-erro';
        if (status === 'EM_ANDAMENTO') return 'status-alerta';
        return '';
    }

    function rotulo(valor) {
        return valor ? String(valor).replace(/_/g, ' ') : '';
    }

    // ---------- Formulário ----------

    async function carregarOpcoes() {
        try {
            const resultado = await Promise.all([
                Api.get('/api/pacientes'),
                Api.get('/api/profissionais?categoria=CIRURGIAO')
            ]);
            cirurgioes = resultado[1] || [];

            Api.preencherSelect(el('cpfPaciente'), resultado[0] || [],
                function (p) { return p.cpf; },
                function (p) { return p.nome + ' — ' + Api.formatarCpf(p.cpf); },
                'Selecione');

            Api.preencherSelect(el('registroCirurgiao'), cirurgioes,
                function (p) { return p.registro; },
                function (p) { return p.nome + (p.areaCirurgica ? ' — ' + rotulo(p.areaCirurgica) : ''); },
                cirurgioes.length ? 'Selecione' : 'Nenhum cirurgião cadastrado');
        } catch (e) {
            erro('Não foi possível carregar pacientes e cirurgiões: ' + e.message);
        }
    }

    // O back-end recusa o agendamento se o tipo não for a área do cirurgião,
    // então o tipo acompanha o cirurgião escolhido.
    function atualizarTipoCirurgia() {
        const registro = el('registroCirurgiao').value;
        const cirurgiao = cirurgioes.find(function (c) { return c.registro === registro; });

        el('tipoCirurgia').value = cirurgiao && cirurgiao.areaCirurgica ? cirurgiao.areaCirurgica : '';
    }

    function coletarFormulario() {
        const duracao = el('duracaoMinutos').value;

        return {
            cpfPaciente: el('cpfPaciente').value,
            registroCirurgiao: el('registroCirurgiao').value,
            descricao: el('descricao').value.trim(),
            tipoCirurgia: el('tipoCirurgia').value,
            dataHoraPrevista: el('dataHoraPrevista').value,
            salaCirurgica: Number(el('salaCirurgica').value),
            duracaoMinutos: duracao ? Number(duracao) : null,
            observacoes: el('observacoes').value.trim(),
            observacoesPreOperatorias: el('observacoesPreOperatorias').value.trim()
        };
    }

    async function agendar(evento) {
        evento.preventDefault();

        const corpo = coletarFormulario();

        if (!corpo.tipoCirurgia) {
            erro('O cirurgião escolhido não tem área cirúrgica cadastrada.');
            return;
        }

        try {
            await Api.send(URL_BASE, 'POST', corpo);
            sucesso('Procedimento agendado com sucesso.');
            el('form-procedimento').reset();
            el('duracaoMinutos').value = 60;
            atualizarTipoCirurgia();
            carregar();
        } catch (e) {
            erro(e.message);
        }
    }

    // ---------- Listagem ----------

    function montarUrl() {
        const parametros = new URLSearchParams();
        const cpf = Api.normalizarCpf(el('f-cpf').value);

        if (el('f-status').value) {
            parametros.set('status', el('f-status').value);
        }

        if (el('f-tipo').value) {
            parametros.set('tipoCirurgia', el('f-tipo').value);
        }

        if (cpf) {
            parametros.set('cpfPaciente', cpf);
        }

        const query = parametros.toString();
        return URL_BASE + (query ? '?' + query : '');
    }

    function botoesDe(procedimento) {
        const id = Api.escapeHtml(procedimento.id);
        let html = '';

        if (procedimento.status === 'AGENDADO') {
            html += '<button type="button" data-acao="INICIAR" data-id="' + id + '">Iniciar</button>';
        }

        if (procedimento.status === 'EM_ANDAMENTO') {
            html += '<button type="button" data-acao="CONCLUIR" data-id="' + id + '">Concluir</button>';
        }

        if (procedimento.status === 'AGENDADO' || procedimento.status === 'PENDENTE') {
            html += '<button type="button" class="perigo" data-acao="CANCELAR" data-id="' + id + '">Cancelar</button>';
        }

        return html || '-';
    }

    function linha(p) {
        return '<tr>' +
            '<td>' + Api.escapeHtml(Api.formatarDataHora(p.dataHoraPrevista)) +
                (p.dataHoraFimPrevista
                    ? '<small>até ' + Api.escapeHtml(Api.formatarDataHora(p.dataHoraFimPrevista)) + '</small>' : '') + '</td>' +
            '<td>' + Api.escapeHtml(p.nomePaciente) +
                '<small>' + Api.escapeHtml(Api.formatarCpf(p.cpfPaciente)) + '</small></td>' +
            '<td>' + Api.escapeHtml(p.nomeCirurgiao) + '<small>' + Api.escapeHtml(p.registroCirurgiao) + '</small></td>' +
            '<td>' + Api.escapeHtml(rotulo(p.tipoCirurgia)) +
                (p.descricao ? '<small>' + Api.escapeHtml(p.descricao) + '</small>' : '') + '</td>' +
            '<td>' + Api.escapeHtml(p.salaCirurgica == null ? '-' : p.salaCirurgica) + '</td>' +
            '<td><span class="status ' + classeStatus(p.status) + '">' + Api.escapeHtml(rotulo(p.status)) + '</span></td>' +
            '<td><div class="acoes-tabela">' + botoesDe(p) + '</div></td>' +
            '</tr>';
    }

    async function carregar() {
        try {
            const lista = (await Api.get(montarUrl())) || [];

            el('lista-procedimentos').innerHTML = lista.length
                ? lista.map(linha).join('')
                : '<tr><td colspan="7" class="texto-vazio">Nenhum procedimento encontrado.</td></tr>';
        } catch (e) {
            erro(e.message);
        }
    }

    async function transicionar(evento) {
        const botao = evento.target.closest('button[data-acao]');

        if (!botao) {
            return;
        }

        try {
            await Api.send(URL_BASE + '/' + botao.dataset.id + '/status', 'PATCH', { acao: botao.dataset.acao });
            sucesso('Procedimento atualizado.');
            carregar();
        } catch (e) {
            erro(e.message);
        }
    }

    document.addEventListener('DOMContentLoaded', function () {
        // A API exige data prevista de hoje em diante (@FutureOrPresent).
        el('dataHoraPrevista').min = Api.paraInputLocal(new Date());

        el('registroCirurgiao').addEventListener('change', atualizarTipoCirurgia);
        el('form-procedimento').addEventListener('submit', agendar);
        el('filtrar').addEventListener('click', carregar);
        el('limpar').addEventListener('click', function () {
            el('f-status').value = '';
            el('f-tipo').value = '';
            el('f-cpf').value = '';
            carregar();
        });
        el('lista-procedimentos').addEventListener('click', transicionar);

        carregarOpcoes();
        carregar();
    });
})();
