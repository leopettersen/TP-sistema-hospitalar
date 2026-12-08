(function () {
    const URL_BASE = '/api/atendimentos';
    const MSG = 'mensagem-atendimentos';

    // Qual categoria de profissional cada modalidade aceita (regra do AtendimentoService).
    const CATEGORIA_POR_MODALIDADE = {
        ROTINA: 'CLINICO',
        ESPECIALIZADA: 'ESPECIALISTA',
        EMERGENCIA: null
    };

    let profissionais = [];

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
        if (status === 'CANCELADO' || status === 'NAO_COMPARECEU') return 'status-erro';
        if (status === 'EM_ANDAMENTO' || status === 'CONFIRMADO') return 'status-alerta';
        return '';
    }

    function rotulo(valor) {
        return valor ? String(valor).replace(/_/g, ' ') : '';
    }

    // ---------- Formulário ----------

    function profissionaisDaModalidade() {
        const categoria = CATEGORIA_POR_MODALIDADE[el('modalidade').value];

        return profissionais.filter(function (p) {
            return !categoria || p.categoria === categoria;
        });
    }

    function preencherProfissionais() {
        const modalidade = el('modalidade').value;
        const lista = profissionaisDaModalidade();
        const obrigatorio = modalidade !== 'EMERGENCIA';

        Api.preencherSelect(el('registroProfissional'), lista,
            function (p) { return p.registro; },
            function (p) {
                return p.nome + (p.especialidade ? ' — ' + p.especialidade : '');
            },
            obrigatorio ? 'Selecione o profissional' : 'Sem profissional (opcional)');

        el('registroProfissional').required = obrigatorio;

        el('dica-profissional').textContent = modalidade === 'ROTINA'
            ? 'Rotina exige médico clínico geral.'
            : modalidade === 'ESPECIALIZADA' ? 'Especializada exige médico especialista.' : '';

        atualizarEspecialidade();
    }

    function atualizarEspecialidade() {
        const registro = el('registroProfissional').value;
        const profissional = profissionais.find(function (p) { return p.registro === registro; });

        el('especialidade').value = profissional && profissional.especialidade ? profissional.especialidade : '';
    }

    function atualizarCamposDaModalidade() {
        const modalidade = el('modalidade').value;

        el('campo-especialidade').classList.toggle('oculto', modalidade !== 'ESPECIALIZADA');
        el('campo-prioridade').classList.toggle('oculto', modalidade !== 'EMERGENCIA');
        el('campo-motivo').classList.toggle('oculto', modalidade === 'EMERGENCIA');

        // Emergência acontece agora: sugere o horário atual.
        if (modalidade === 'EMERGENCIA' && !el('horario').value) {
            el('horario').value = Api.paraInputLocal(new Date());
        }

        preencherProfissionais();
    }

    async function carregarOpcoes() {
        try {
            const resultado = await Promise.all([Api.get('/api/pacientes'), Api.get('/api/profissionais')]);
            const pacientes = resultado[0] || [];
            profissionais = resultado[1] || [];

            Api.preencherSelect(el('cpfPaciente'), pacientes,
                function (p) { return p.cpf; },
                function (p) { return p.nome + ' — ' + Api.formatarCpf(p.cpf); },
                'Selecione');

            Api.preencherSelect(el('f-profissional'), profissionais,
                function (p) { return p.registro; },
                function (p) { return p.nome; },
                'Todos');

            preencherProfissionais();
        } catch (e) {
            erro('Não foi possível carregar pacientes e profissionais: ' + e.message);
        }
    }

    function coletarFormulario() {
        const modalidade = el('modalidade').value;

        return {
            modalidade: modalidade,
            cpfPaciente: el('cpfPaciente').value,
            registroProfissional: el('registroProfissional').value || null,
            horario: el('horario').value,
            observacoes: el('observacoes').value.trim(),
            motivo: modalidade === 'ROTINA' ? (el('motivo').value.trim() || null) : null,
            especialidade: modalidade === 'ESPECIALIZADA' ? (el('especialidade').value || null) : null,
            prioridade: modalidade === 'EMERGENCIA' ? el('prioridade').value : null
        };
    }

    async function agendar(evento) {
        evento.preventDefault();

        try {
            await Api.send(URL_BASE, 'POST', coletarFormulario());
            sucesso('Atendimento agendado com sucesso.');
            el('form-atendimento').reset();
            atualizarCamposDaModalidade();
            carregar();
        } catch (e) {
            erro(e.message);
        }
    }

    // ---------- Listagem ----------

    function montarUrl() {
        const parametros = new URLSearchParams();
        const cpf = Api.normalizarCpf(el('f-cpf').value);

        [['status', 'f-status'], ['modalidade', 'f-modalidade'], ['estagio', 'f-estagio'],
            ['ordenarPor', 'f-ordenar'], ['registroProfissional', 'f-profissional']
        ].forEach(function (par) {
            if (el(par[1]).value) {
                parametros.set(par[0], el(par[1]).value);
            }
        });

        if (cpf) {
            parametros.set('cpfPaciente', cpf);
        }

        if (el('f-de').value) {
            parametros.set('de', el('f-de').value + 'T00:00:00');
        }

        if (el('f-ate').value) {
            parametros.set('ate', el('f-ate').value + 'T23:59:59');
        }

        const query = parametros.toString();
        return URL_BASE + (query ? '?' + query : '');
    }

    function acoesDisponiveis(a) {
        if (a.modalidade === 'EMERGENCIA') {
            if (a.estagioEmergencia === 'AGUARDANDO') return [['Iniciar', 'INICIAR', '']];
            if (a.estagioEmergencia === 'INICIADO') return [['Concluir', 'CONCLUIR', '']];
            return [];
        }

        if (a.status === 'AGENDADO') {
            return [['Confirmar', 'CONFIRMAR', ''], ['Cancelar', 'CANCELAR', 'perigo']];
        }

        if (a.status === 'CONFIRMADO') {
            return [['Iniciar', 'INICIAR', ''], ['Não compareceu', 'NAO_COMPARECEU', 'neutro'],
                ['Cancelar', 'CANCELAR', 'perigo']];
        }

        if (a.status === 'EM_ANDAMENTO') {
            return [['Concluir', 'CONCLUIR', '']];
        }

        return [];
    }

    function detalhes(a) {
        if (a.modalidade === 'ROTINA') return a.motivo || '-';
        if (a.modalidade === 'ESPECIALIZADA') return a.especialidade || '-';
        return a.prioridade ? 'Prioridade ' + a.prioridade : '-';
    }

    function linha(a) {
        const botoes = acoesDisponiveis(a).map(function (b) {
            return '<button type="button" class="' + b[2] + '" data-acao="' + b[1] +
                '" data-id="' + Api.escapeHtml(a.id) + '">' + b[0] + '</button>';
        }).join('');

        return '<tr>' +
            '<td>' + Api.escapeHtml(Api.formatarDataHora(a.horario)) + '</td>' +
            '<td>' + Api.escapeHtml(a.nomePaciente) +
                '<small>' + Api.escapeHtml(Api.formatarCpf(a.cpfPaciente)) + '</small></td>' +
            '<td>' + Api.escapeHtml(a.nomeProfissional || 'Não atribuído') + '</td>' +
            '<td>' + Api.escapeHtml(rotulo(a.modalidade)) + '</td>' +
            '<td>' + Api.escapeHtml(detalhes(a)) + '</td>' +
            '<td><span class="status ' + classeStatus(a.status) + '">' + Api.escapeHtml(rotulo(a.status)) +
                (a.estagioEmergencia ? ' / ' + Api.escapeHtml(a.estagioEmergencia) : '') + '</span></td>' +
            '<td><div class="acoes-tabela">' + (botoes || '-') + '</div></td>' +
            '</tr>';
    }

    async function carregar() {
        try {
            const lista = (await Api.get(montarUrl())) || [];

            el('lista-atendimentos').innerHTML = lista.length
                ? lista.map(linha).join('')
                : '<tr><td colspan="7" class="texto-vazio">Nenhum atendimento encontrado.</td></tr>';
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
            sucesso('Atendimento atualizado.');
            carregar();
        } catch (e) {
            erro(e.message);
        }
    }

    function limparFiltros() {
        ['f-status', 'f-modalidade', 'f-estagio', 'f-ordenar', 'f-de', 'f-ate', 'f-cpf', 'f-profissional']
            .forEach(function (id) { el(id).value = ''; });
        carregar();
    }

    document.addEventListener('DOMContentLoaded', function () {
        el('modalidade').addEventListener('change', atualizarCamposDaModalidade);
        el('registroProfissional').addEventListener('change', atualizarEspecialidade);
        el('form-atendimento').addEventListener('submit', agendar);
        el('filtrar').addEventListener('click', carregar);
        el('limpar').addEventListener('click', limparFiltros);
        el('lista-atendimentos').addEventListener('click', transicionar);

        atualizarCamposDaModalidade();
        carregarOpcoes();
        carregar();
    });
})();
