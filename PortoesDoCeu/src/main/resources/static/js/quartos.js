(function () {
    const URL_BASE = '/api/quartos';
    const MSG = 'mensagem-quartos';

    let editando = null;

    function el(id) {
        return document.getElementById(id);
    }

    function mensagem(texto, tipo) {
        Api.mostrarMensagem(MSG, texto, tipo || 'erro');
    }

    function erroApi(e) {
        return e.message || 'Não foi possível concluir a operação.';
    }

    function classeSituacao(situacao) {
        if (situacao === 'LIVRE') return 'status-ok';
        if (situacao === 'OCUPADO') return 'status-neutro';
        return 'status-alerta';
    }

    // ---------- Listagem ----------

    function montarUrl() {
        const parametros = new URLSearchParams();

        [['situacao', 'f-situacao'], ['tipo', 'f-tipo'], ['andar', 'f-andar'], ['disponivel', 'f-disponivel']]
            .forEach(function (par) {
                const valor = el(par[1]).value;

                if (valor !== '') {
                    parametros.set(par[0], valor);
                }
            });

        const query = parametros.toString();
        return URL_BASE + (query ? '?' + query : '');
    }

    function botoes(quarto) {
        const numero = Api.escapeHtml(quarto.numero);
        let html = '<button type="button" data-acao="editar" data-numero="' + numero + '">Editar</button>';

        if (quarto.situacao === 'EM_LIMPEZA') {
            html += '<button type="button" data-acao="concluir-limpeza" data-numero="' + numero + '">Concluir limpeza</button>';
        }

        if (quarto.situacao === 'MANUTENCAO') {
            html += '<button type="button" data-acao="concluir-manutencao" data-numero="' + numero + '">Concluir manutenção</button>';
        } else if (quarto.leitosOcupados === 0) {
            html += '<button type="button" class="neutro" data-acao="iniciar-manutencao" data-numero="' + numero + '">Manutenção</button>';
        }

        if (quarto.leitosOcupados === 0) {
            html += '<button type="button" class="perigo" data-acao="excluir" data-numero="' + numero + '">Excluir</button>';
        }

        return html;
    }

    function linha(quarto) {
        return '<tr>' +
            '<td>' + Api.escapeHtml(quarto.numero) + '</td>' +
            '<td>' + Api.escapeHtml(quarto.tipoQuarto) + '</td>' +
            '<td>' + Api.escapeHtml(quarto.andar == null ? '-' : quarto.andar) + '</td>' +
            '<td>' + Api.escapeHtml(quarto.capacidadeMaxima) + '</td>' +
            '<td>' + Api.escapeHtml(quarto.leitosOcupados) + '</td>' +
            '<td>' + Api.escapeHtml(quarto.leitosDisponiveis) + '</td>' +
            '<td><span class="status ' + classeSituacao(quarto.situacao) + '">' +
                Api.escapeHtml(String(quarto.situacao).replace(/_/g, ' ')) + '</span></td>' +
            '<td><div class="acoes-tabela">' + botoes(quarto) + '</div></td>' +
            '</tr>';
    }

    async function carregar() {
        try {
            const quartos = (await Api.get(montarUrl())) || [];

            el('lista-quartos').innerHTML = quartos.length
                ? quartos.map(linha).join('')
                : '<tr><td colspan="8" class="texto-vazio">Nenhum quarto encontrado.</td></tr>';
        } catch (e) {
            mensagem('Não foi possível carregar os quartos: ' + erroApi(e));
        }
    }

    // ---------- Formulário ----------

    // OCUPADO é calculado pelas internações: nunca pode ser escolhido à mão.
    // Só aparece (travado) quando se edita um quarto que já tem pacientes.
    function configurarSituacao(quarto) {
        const select = el('situacao');
        const opcaoOcupado = Array.prototype.find.call(select.options, function (o) { return o.value === 'OCUPADO'; });
        const ocupado = Boolean(quarto) && quarto.leitosOcupados > 0;

        opcaoOcupado.disabled = !ocupado;
        select.disabled = ocupado;
        el('dica-situacao').textContent = ocupado
            ? 'Quarto com pacientes internados: a situação é controlada pelas internações.'
            : '';

        select.value = ocupado ? 'OCUPADO' : (quarto ? quarto.situacao : 'LIVRE');
    }

    function abrir(quarto) {
        editando = quarto ? quarto.numero : null;
        el('form-quarto').reset();
        el('form-painel').classList.remove('oculto');
        el('form-titulo').textContent = editando !== null ? 'Editar quarto ' + editando : 'Cadastrar quarto';
        el('numero').disabled = editando !== null;

        if (quarto) {
            el('numero').value = quarto.numero;
            el('capacidadeMaxima').value = quarto.capacidadeMaxima;
            el('capacidadeMaxima').min = Math.max(1, quarto.leitosOcupados);
            el('tipoQuarto').value = quarto.tipoQuarto;
            el('andar').value = quarto.andar == null ? '' : quarto.andar;
        } else {
            el('capacidadeMaxima').min = 1;
        }

        configurarSituacao(quarto);
        Api.limparMensagem(MSG);
        el('form-painel').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }

    function fechar() {
        el('form-painel').classList.add('oculto');
        el('numero').disabled = false;
        el('situacao').disabled = false;
        editando = null;
    }

    function coletar() {
        const andar = el('andar').value;

        return {
            numero: Number(el('numero').value),
            capacidadeMaxima: Number(el('capacidadeMaxima').value),
            tipoQuarto: el('tipoQuarto').value,
            situacao: el('situacao').value,
            andar: andar === '' ? null : Number(andar)
        };
    }

    function validar(corpo) {
        if (!Number.isInteger(corpo.numero) || corpo.numero <= 0) {
            return 'Informe um número de quarto maior que zero.';
        }

        if (!Number.isInteger(corpo.capacidadeMaxima) || corpo.capacidadeMaxima <= 0) {
            return 'A capacidade máxima deve ser um número inteiro maior que zero.';
        }

        if (corpo.andar !== null && (!Number.isInteger(corpo.andar) || corpo.andar < 0)) {
            return 'O andar deve ser um número inteiro igual ou maior que zero.';
        }

        return null;
    }

    async function salvar(evento) {
        evento.preventDefault();

        const corpo = coletar();
        const problema = validar(corpo);

        if (problema) {
            mensagem(problema);
            return;
        }

        try {
            const url = URL_BASE + (editando !== null ? '/' + editando : '');
            await Api.send(url, editando !== null ? 'PUT' : 'POST', corpo);
            fechar();
            mensagem('Quarto salvo com sucesso.', 'sucesso');
            await carregar();
        } catch (e) {
            mensagem('Não foi possível salvar o quarto: ' + erroApi(e));
        }
    }

    // ---------- Ações da tabela ----------

    async function tratarAcao(evento) {
        const botao = evento.target.closest('button[data-acao]');

        if (!botao) {
            return;
        }

        const numero = botao.dataset.numero;
        const acao = botao.dataset.acao;

        try {
            if (acao === 'editar') {
                abrir(await Api.get(URL_BASE + '/' + numero));
                return;
            }

            if (acao === 'excluir') {
                if (!window.confirm('Excluir o quarto ' + numero + '?')) {
                    return;
                }

                await Api.send(URL_BASE + '/' + numero, 'DELETE');
                mensagem('Quarto excluído.', 'sucesso');
            } else {
                await Api.send(URL_BASE + '/' + numero + '/' + acao, 'PATCH');
                mensagem('Situação do quarto atualizada.', 'sucesso');
            }

            await carregar();
        } catch (e) {
            mensagem('Não foi possível concluir a ação: ' + erroApi(e));
        }
    }

    document.addEventListener('DOMContentLoaded', function () {
        el('novo').addEventListener('click', function () { abrir(null); });
        el('cancelar').addEventListener('click', fechar);
        el('filtrar').addEventListener('click', carregar);
        el('form-quarto').addEventListener('submit', salvar);
        el('lista-quartos').addEventListener('click', tratarAcao);

        carregar();
    });
})();
