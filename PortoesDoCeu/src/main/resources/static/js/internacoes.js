(function () {
    const URL_BASE = '/api/internacoes';
    const MSG = 'mensagem-internacoes';

    let internacoes = [];
    let internacaoSelecionada = null;

    function el(id) {
        return document.getElementById(id);
    }

    function erro(texto) {
        Api.mostrarMensagem(MSG, texto, 'erro');
    }

    function sucesso(texto) {
        Api.mostrarMensagem(MSG, texto, 'sucesso');
    }

    // ---------- Janelas ----------

    function abrirJanela(id) {
        el(id).classList.add('aberta');
    }

    function fecharJanela(id) {
        el(id).classList.remove('aberta');
    }

    // ---------- Carregamento de opções ----------

    async function carregarPacientesEProfissionais() {
        try {
            const [pacientes, profissionais] = await Promise.all([
                Api.get('/api/pacientes'),
                Api.get('/api/profissionais')
            ]);

            Api.preencherSelect(el('cpfPaciente'), pacientes,
                function (p) { return p.cpf; },
                function (p) { return p.nome + ' — ' + Api.formatarCpf(p.cpf); },
                'Selecione o paciente');

            Api.preencherSelect(el('registroProfissional'), profissionais,
                function (p) { return p.registro; },
                function (p) { return p.nome + ' (' + p.categoria + ')'; },
                'Selecione o profissional');
        } catch (e) {
            erro('Não foi possível carregar pacientes e profissionais: ' + e.message);
        }
    }

    async function buscarQuartosDisponiveis() {
        return (await Api.get('/api/quartos/disponiveis')) || [];
    }

    function rotuloQuarto(q) {
        return 'Quarto ' + q.numero + ' — ' + q.tipoQuarto +
            ' (' + q.leitosDisponiveis + (q.leitosDisponiveis === 1 ? ' leito livre)' : ' leitos livres)');
    }

    async function carregarQuartos() {
        try {
            const quartos = await buscarQuartosDisponiveis();

            Api.preencherSelect(el('numeroQuarto'), quartos,
                function (q) { return q.numero; }, rotuloQuarto, 'Selecione o quarto');

            if (!quartos.length) {
                el('numeroQuarto').options[0].textContent = 'Nenhum quarto com vaga';
            }
        } catch (e) {
            erro('Não foi possível carregar os quartos: ' + e.message);
        }
    }

    // ---------- Listagem ----------

    function montarParametros(ativa) {
        const parametros = new URLSearchParams();
        const cpf = Api.normalizarCpf(el('f-cpf').value);
        const quarto = el('f-quarto').value;

        // A API trata "sem filtro de situação" como "somente ativas".
        // Por isso "Todas" é montado aqui, juntando ativas e finalizadas.
        parametros.set('ativa', ativa);

        if (cpf) {
            parametros.set('cpfPaciente', cpf);
        }

        if (quarto) {
            parametros.set('numeroQuarto', quarto);
        }

        return parametros.toString();
    }

    async function buscarInternacoes() {
        const situacao = el('f-ativa').value;

        if (situacao !== '') {
            return (await Api.get(URL_BASE + '?' + montarParametros(situacao))) || [];
        }

        const [ativas, finalizadas] = await Promise.all([
            Api.get(URL_BASE + '?' + montarParametros('true')),
            Api.get(URL_BASE + '?' + montarParametros('false'))
        ]);

        return (ativas || []).concat(finalizadas || []).sort(function (a, b) {
            return String(b.horario).localeCompare(String(a.horario));
        });
    }

    function linha(internacao) {
        const botoes = internacao.ativa
            ? '<button type="button" data-acao="alta" data-id="' + Api.escapeHtml(internacao.id) + '">Dar alta</button>' +
              '<button type="button" class="neutro" data-acao="transferir" data-id="' + Api.escapeHtml(internacao.id) + '">Transferir</button>'
            : '-';

        return '<tr>' +
            '<td>' + Api.escapeHtml(internacao.nomePaciente) +
                '<small>' + Api.escapeHtml(Api.formatarCpf(internacao.cpfPaciente)) + '</small></td>' +
            '<td>' + Api.escapeHtml(internacao.numeroQuarto) +
                '<small>' + Api.escapeHtml(internacao.tipoQuarto || '') + '</small></td>' +
            '<td>' + Api.escapeHtml(Api.formatarDataHora(internacao.horario)) + '</td>' +
            '<td>' + Api.escapeHtml(Api.formatarData(internacao.altaPrevista)) + '</td>' +
            '<td>' + Api.escapeHtml(Api.formatarDataHora(internacao.dataAlta)) + '</td>' +
            '<td>' + Api.escapeHtml(internacao.registroProfissional || 'Não informado') + '</td>' +
            '<td><span class="status ' + (internacao.ativa ? 'status-ok' : 'status-neutro') + '">' +
                (internacao.ativa ? 'ATIVA' : 'FINALIZADA') + '</span></td>' +
            '<td><div class="acoes-tabela">' + botoes + '</div></td>' +
            '</tr>';
    }

    async function carregar() {
        try {
            internacoes = await buscarInternacoes();

            el('lista-internacoes').innerHTML = internacoes.length
                ? internacoes.map(linha).join('')
                : '<tr><td colspan="8" class="texto-vazio">Nenhuma internação encontrada.</td></tr>';
        } catch (e) {
            erro(e.message);
        }
    }

    async function atualizarTudo() {
        await Promise.all([carregarQuartos(), carregar()]);
    }

    // ---------- Nova internação ----------

    async function internar(evento) {
        evento.preventDefault();

        const corpo = {
            cpfPaciente: el('cpfPaciente').value,
            registroProfissional: el('registroProfissional').value,
            numeroQuarto: Number(el('numeroQuarto').value),
            altaPrevista: el('altaPrevista').value,
            observacoes: el('observacoes').value.trim()
        };

        try {
            await Api.send(URL_BASE, 'POST', corpo);
            sucesso('Internação registrada com sucesso.');
            el('form-internacao').reset();
            await atualizarTudo();
        } catch (e) {
            erro(e.message);
        }
    }

    // ---------- Alta ----------

    function abrirAlta(internacao) {
        internacaoSelecionada = internacao;
        Api.limparMensagem('mensagem-alta');
        el('alta-paciente').textContent = internacao.nomePaciente + ' — quarto ' + internacao.numeroQuarto;

        const agora = Api.paraInputLocal(new Date());
        el('dataAlta').value = agora;
        el('dataAlta').max = agora;
        abrirJanela('janela-alta');
    }

    async function confirmarAlta(evento) {
        evento.preventDefault();

        try {
            await Api.send(URL_BASE + '/' + internacaoSelecionada.id + '/alta', 'PATCH', {
                dataAlta: el('dataAlta').value
            });

            fecharJanela('janela-alta');
            sucesso('Alta registrada. O quarto foi liberado para limpeza.');
            await atualizarTudo();
        } catch (e) {
            Api.mostrarMensagem('mensagem-alta', e.message, 'erro');
        }
    }

    // ---------- Transferência ----------

    async function abrirTransferencia(internacao) {
        internacaoSelecionada = internacao;
        Api.limparMensagem('mensagem-transferencia');
        el('transferencia-paciente').textContent =
            internacao.nomePaciente + ' — está no quarto ' + internacao.numeroQuarto;

        try {
            const quartos = (await buscarQuartosDisponiveis()).filter(function (q) {
                return q.numero !== internacao.numeroQuarto;
            });

            Api.preencherSelect(el('novoNumeroQuarto'), quartos,
                function (q) { return q.numero; }, rotuloQuarto,
                quartos.length ? 'Selecione o quarto' : 'Nenhum outro quarto com vaga');

            abrirJanela('janela-transferencia');
        } catch (e) {
            erro('Não foi possível carregar os quartos: ' + e.message);
        }
    }

    async function confirmarTransferencia(evento) {
        evento.preventDefault();

        try {
            await Api.send(URL_BASE + '/' + internacaoSelecionada.id + '/quarto', 'PATCH', {
                novoNumeroQuarto: Number(el('novoNumeroQuarto').value)
            });

            fecharJanela('janela-transferencia');
            sucesso('Paciente transferido de quarto.');
            await atualizarTudo();
        } catch (e) {
            Api.mostrarMensagem('mensagem-transferencia', e.message, 'erro');
        }
    }

    // ---------- Eventos ----------

    function configurarEventos() {
        el('form-internacao').addEventListener('submit', internar);
        el('form-alta').addEventListener('submit', confirmarAlta);
        el('form-transferencia').addEventListener('submit', confirmarTransferencia);
        el('filtrar').addEventListener('click', carregar);

        el('limpar').addEventListener('click', function () {
            el('f-ativa').value = '';
            el('f-cpf').value = '';
            el('f-quarto').value = '';
            carregar();
        });

        el('lista-internacoes').addEventListener('click', function (evento) {
            const botao = evento.target.closest('button[data-acao]');

            if (!botao) {
                return;
            }

            const internacao = internacoes.find(function (i) { return i.id === botao.dataset.id; });

            if (!internacao) {
                return;
            }

            if (botao.dataset.acao === 'alta') {
                abrirAlta(internacao);
            } else {
                abrirTransferencia(internacao);
            }
        });

        document.querySelectorAll('[data-fechar]').forEach(function (botao) {
            botao.addEventListener('click', function () { fecharJanela(botao.dataset.fechar); });
        });

        document.querySelectorAll('.janela-fundo').forEach(function (fundo) {
            fundo.addEventListener('click', function (evento) {
                if (evento.target === fundo) {
                    fecharJanela(fundo.id);
                }
            });
        });

        document.addEventListener('keydown', function (evento) {
            if (evento.key === 'Escape') {
                document.querySelectorAll('.janela-fundo.aberta').forEach(function (fundo) {
                    fecharJanela(fundo.id);
                });
            }
        });

        // A API exige alta prevista hoje ou depois (@FutureOrPresent).
        el('altaPrevista').min = Api.paraInputData(new Date());
    }

    document.addEventListener('DOMContentLoaded', function () {
        configurarEventos();
        carregarPacientesEProfissionais();
        atualizarTudo();
    });
})();
