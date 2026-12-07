(function () {
    const URL_BASE = '/api/pacientes';
    const MSG_PAGINA = 'mensagem-pacientes';
    const MSG_MODAL = 'mensagem-modal-paciente';

    let pacientes = [];
    let cpfEmEdicao = null;
    let modoVisualizacao = false;
    let timerFiltro = null;

    function el(id) {
        return document.getElementById(id);
    }

    function abrirModal() {
        el('modal-cadastro-paciente').classList.add('aberto');
    }

    function fecharModal() {
        el('modal-cadastro-paciente').classList.remove('aberto');
        Api.limparMensagem(MSG_MODAL);
    }

    function camposPaciente() {
        return ['nome', 'cpf', 'dataNascimento', 'telefone', 'endereco', 'email']
            .map(function (id) { return el(id); });
    }

    function modoLeitura(ativo) {
        modoVisualizacao = ativo;

        camposPaciente().forEach(function (campo) {
            if (campo) {
                campo.disabled = ativo;
            }
        });

        el('btn-salvar-paciente').classList.toggle('oculto', ativo);
        el('btn-cancelar-modal').textContent = ativo ? 'Fechar' : 'Cancelar';
    }

    function prepararCadastro() {
        cpfEmEdicao = null;
        el('form-paciente').reset();
        modoLeitura(false);
        el('cpf').disabled = false;
        el('titulo-modal-paciente').textContent = 'Cadastro de Paciente';
        el('btn-salvar-paciente').textContent = 'Cadastrar';
        Api.limparMensagem(MSG_MODAL);
        abrirModal();
    }

    function preencherFormulario(paciente) {
        el('nome').value = paciente.nome || '';
        el('cpf').value = paciente.cpf || '';
        el('dataNascimento').value = paciente.dataNascimento || '';
        el('telefone').value = paciente.telefone || '';
        el('endereco').value = paciente.endereco || '';
        el('email').value = paciente.email || '';
    }

    function prepararEdicao(paciente) {
        cpfEmEdicao = paciente.cpf;
        el('form-paciente').reset();
        preencherFormulario(paciente);
        modoLeitura(false);
        el('cpf').disabled = true;
        el('titulo-modal-paciente').textContent = 'Editar Paciente';
        el('btn-salvar-paciente').textContent = 'Salvar';
        Api.limparMensagem(MSG_MODAL);
        abrirModal();
    }

    function prepararVisualizacao(paciente) {
        cpfEmEdicao = null;
        el('form-paciente').reset();
        preencherFormulario(paciente);
        modoLeitura(true);
        el('titulo-modal-paciente').textContent = 'Detalhes do Paciente';
        Api.limparMensagem(MSG_MODAL);
        abrirModal();
    }

    function coletar() {
        return {
            cpf: Api.normalizarCpf(el('cpf').value),
            nome: el('nome').value.trim(),
            dataNascimento: el('dataNascimento').value,
            telefone: el('telefone').value.trim(),
            endereco: el('endereco').value.trim(),
            email: el('email').value.trim()
        };
    }

    function renderizar(lista) {
        const corpo = el('corpo-pacientes');
        corpo.innerHTML = '';

        if (!lista.length) {
            corpo.innerHTML = '<tr><td colspan="4" class="texto-vazio">Nenhum paciente encontrado.</td></tr>';
            return;
        }

        lista.forEach(function (paciente) {
            const tr = document.createElement('tr');
            tr.innerHTML =
                '<td>' + Api.escapeHtml(Api.formatarCpf(paciente.cpf)) + '</td>' +
                '<td>' + Api.escapeHtml(paciente.nome) + '</td>' +
                '<td>' + Api.escapeHtml(paciente.telefone || '') + '</td>' +
                '<td><div class="acoes-tabela">' +
                    '<button type="button" class="btn-acao btn-ver" data-acao="ver" data-cpf="' + Api.escapeHtml(paciente.cpf) + '">Ver</button>' +
                    '<button type="button" class="btn-acao btn-editar" data-acao="editar" data-cpf="' + Api.escapeHtml(paciente.cpf) + '">Editar</button>' +
                    '<button type="button" class="btn-acao btn-excluir" data-acao="excluir" data-cpf="' + Api.escapeHtml(paciente.cpf) + '">Excluir</button>' +
                '</div></td>';
            corpo.appendChild(tr);
        });
    }

    function montarUrl() {
        const parametros = new URLSearchParams();
        const nome = el('filtro-nome').value.trim();
        const cpf = Api.normalizarCpf(el('filtro-cpf').value);

        if (nome) {
            parametros.append('nome', nome);
        }

        if (cpf) {
            parametros.append('cpf', cpf);
        }

        const consulta = parametros.toString();
        return URL_BASE + (consulta ? '?' + consulta : '');
    }

    async function carregar() {
        try {
            pacientes = (await Api.get(montarUrl())) || [];
            renderizar(pacientes);
        } catch (erro) {
            Api.mostrarMensagem(MSG_PAGINA, erro.message, 'erro');
        }
    }

    function agendarFiltro() {
        clearTimeout(timerFiltro);
        timerFiltro = setTimeout(carregar, 300);
    }

    async function buscarPaciente(cpf) {
        const encontrado = pacientes.find(function (paciente) {
            return paciente.cpf === cpf;
        });

        if (encontrado) {
            return encontrado;
        }

        return await Api.get(URL_BASE + '/' + encodeURIComponent(cpf));
    }

    async function tratarAcao(acao, cpf) {
        try {
            const paciente = await buscarPaciente(cpf);

            if (acao === 'ver') {
                prepararVisualizacao(paciente);
            } else if (acao === 'editar') {
                prepararEdicao(paciente);
            } else if (acao === 'excluir') {
                if (!window.confirm('Excluir o paciente ' + paciente.nome + '?')) {
                    return;
                }

                await Api.send(URL_BASE + '/' + encodeURIComponent(cpf), 'DELETE');
                Api.mostrarMensagem(MSG_PAGINA, 'Paciente excluído com sucesso.', 'sucesso');
                carregar();
            }
        } catch (erro) {
            Api.mostrarMensagem(MSG_PAGINA, erro.message, 'erro');
        }
    }

    async function salvar(evento) {
        evento.preventDefault();

        if (modoVisualizacao) {
            return;
        }

        const dados = coletar();

        try {
            if (cpfEmEdicao) {
                await Api.send(URL_BASE + '/' + encodeURIComponent(cpfEmEdicao), 'PUT', dados);
                Api.mostrarMensagem(MSG_PAGINA, 'Paciente atualizado com sucesso.', 'sucesso');
            } else {
                await Api.send(URL_BASE, 'POST', dados);
                Api.mostrarMensagem(MSG_PAGINA, 'Paciente cadastrado com sucesso.', 'sucesso');
            }

            fecharModal();
            carregar();
        } catch (erro) {
            Api.mostrarMensagem(MSG_MODAL, erro.message, 'erro');
        }
    }

    function configurarEventos() {
        el('btn-novo-paciente').addEventListener('click', prepararCadastro);
        el('btn-fechar-modal').addEventListener('click', fecharModal);
        el('btn-cancelar-modal').addEventListener('click', fecharModal);
        el('form-paciente').addEventListener('submit', salvar);

        document.querySelector('.filtros-pacientes .btn-filtrar').addEventListener('click', carregar);
        el('filtro-nome').addEventListener('input', agendarFiltro);
        el('filtro-cpf').addEventListener('input', agendarFiltro);

        el('corpo-pacientes').addEventListener('click', function (evento) {
            const botao = evento.target.closest('button[data-acao]');

            if (!botao) {
                return;
            }

            tratarAcao(botao.dataset.acao, botao.dataset.cpf);
        });

        const modal = el('modal-cadastro-paciente');
        modal.addEventListener('click', function (evento) {
            if (evento.target === modal) {
                fecharModal();
            }
        });

        document.addEventListener('keydown', function (evento) {
            if (evento.key === 'Escape' && modal.classList.contains('aberto')) {
                fecharModal();
            }
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        configurarEventos();
        carregar();
    });
})();
