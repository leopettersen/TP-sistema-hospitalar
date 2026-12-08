(function () {
    const URL_PROFISSIONAIS = '/api/profissionais';
    const URL_PACIENTES = '/api/pacientes';
    const URL_ATENDIMENTOS = '/api/atendimentos';

    const MSG_PAGINA = 'mensagem-profissionais';
    const MSG_MODAL_PROFISSIONAL = 'mensagem-modal-profissional';
    const MSG_MODAL_ATENDIMENTO = 'mensagem-modal-atendimento';

    let profissionais = [];
    let registroEmEdicao = null;
    let modoVisualizacao = false;
    let timerFiltro = null;

    function el(id) {
        return document.getElementById(id);
    }

    function abrirModal(id) {
        el(id).classList.add('aberto');
    }

    function fecharModal(id) {
        el(id).classList.remove('aberto');
    }

    function fecharModalProfissional() {
        fecharModal('modal-cadastro-profissional');
        Api.limparMensagem(MSG_MODAL_PROFISSIONAL);
    }

    function fecharModalAtendimento() {
        fecharModal('modal-cadastro-atendimento');
        Api.limparMensagem(MSG_MODAL_ATENDIMENTO);
    }

    function camposProfissional() {
        return ['nome', 'registro', 'categoria', 'especialidade', 'areaCirurgica', 'telefone', 'email']
            .map(function (id) { return el(id); });
    }

    function modoLeituraProfissional(ativo) {
        modoVisualizacao = ativo;

        camposProfissional().forEach(function (campo) {
            if (campo) {
                campo.disabled = ativo;
            }
        });

        el('btn-salvar-profissional').classList.toggle('oculto', ativo);
        el('btn-cancelar-modal-profissional').textContent = ativo ? 'Fechar' : 'Cancelar';
    }

    function atualizarCamposCondicionais() {
        const categoria = el('categoria').value;
        const campoEspecialidade = el('especialidade');
        const campoArea = el('areaCirurgica');

        campoEspecialidade.classList.toggle('oculto', categoria !== 'ESPECIALISTA');
        campoArea.classList.toggle('oculto', categoria !== 'CIRURGIAO');

        if (categoria !== 'ESPECIALISTA') {
            campoEspecialidade.value = '';
        }

        if (categoria !== 'CIRURGIAO') {
            campoArea.value = '';
        }
    }

    function prepararCadastroProfissional() {
        registroEmEdicao = null;
        el('form-profissional').reset();
        modoLeituraProfissional(false);
        el('registro').disabled = false;
        atualizarCamposCondicionais();
        el('titulo-modal-profissional').textContent = 'Cadastro de Profissional';
        el('btn-salvar-profissional').textContent = 'Cadastrar';
        Api.limparMensagem(MSG_MODAL_PROFISSIONAL);
        abrirModal('modal-cadastro-profissional');
    }

    function preencherFormularioProfissional(profissional) {
        el('nome').value = profissional.nome || '';
        el('registro').value = profissional.registro || '';
        el('categoria').value = profissional.categoria || '';
        el('especialidade').value = profissional.especialidade || '';
        el('areaCirurgica').value = profissional.areaCirurgica || '';
        el('telefone').value = profissional.telefone || '';
        el('email').value = profissional.email || '';
        atualizarCamposCondicionais();
    }

    function prepararEdicaoProfissional(profissional) {
        registroEmEdicao = profissional.registro;
        el('form-profissional').reset();
        preencherFormularioProfissional(profissional);
        modoLeituraProfissional(false);
        el('registro').disabled = true;
        el('categoria').disabled = true;
        el('titulo-modal-profissional').textContent = 'Editar Profissional';
        el('btn-salvar-profissional').textContent = 'Salvar';
        Api.limparMensagem(MSG_MODAL_PROFISSIONAL);
        abrirModal('modal-cadastro-profissional');
    }

    function prepararVisualizacaoProfissional(profissional) {
        registroEmEdicao = null;
        el('form-profissional').reset();
        preencherFormularioProfissional(profissional);
        modoLeituraProfissional(true);
        el('titulo-modal-profissional').textContent = 'Detalhes do Profissional';
        Api.limparMensagem(MSG_MODAL_PROFISSIONAL);
        abrirModal('modal-cadastro-profissional');
    }

    function coletarProfissional() {
        const categoria = el('categoria').value;
        const dados = {
            registro: el('registro').value.trim(),
            nome: el('nome').value.trim(),
            telefone: el('telefone').value.trim(),
            email: el('email').value.trim(),
            categoria: categoria
        };

        if (categoria === 'ESPECIALISTA') {
            dados.especialidade = el('especialidade').value.trim();
        }

        if (categoria === 'CIRURGIAO') {
            dados.areaCirurgica = el('areaCirurgica').value;
        }

        return dados;
    }

    function validarProfissional(dados) {
        if (!dados.registro || !dados.nome || !dados.categoria) {
            throw new Error('Preencha registro, nome e categoria.');
        }

        if (dados.categoria === 'ESPECIALISTA' && !dados.especialidade) {
            throw new Error('Informe a especialidade do especialista.');
        }

        if (dados.categoria === 'CIRURGIAO' && !dados.areaCirurgica) {
            throw new Error('Informe a área cirúrgica do cirurgião.');
        }
    }

    function descricaoEspecialidade(profissional) {
        if (profissional.categoria === 'ESPECIALISTA') {
            return profissional.especialidade || 'Especialista';
        }

        if (profissional.categoria === 'CIRURGIAO') {
            return profissional.areaCirurgica || 'Cirurgião';
        }

        return 'Clínico';
    }

    function filtrarPorRegistro(lista) {
        const registro = el('filtro-registro').value.trim().toLowerCase();

        if (!registro) {
            return lista;
        }

        return lista.filter(function (profissional) {
            return (profissional.registro || '').toLowerCase().indexOf(registro) >= 0;
        });
    }

    function renderizar(lista) {
        const corpo = el('corpo-profissionais');
        corpo.innerHTML = '';

        if (!lista.length) {
            corpo.innerHTML = '<tr><td colspan="4" class="texto-vazio">Nenhum profissional encontrado.</td></tr>';
            return;
        }

        lista.forEach(function (profissional) {
            const tr = document.createElement('tr');
            tr.innerHTML =
                '<td>' + Api.escapeHtml(profissional.nome) + '</td>' +
                '<td>' + Api.escapeHtml(profissional.registro) + '</td>' +
                '<td>' + Api.escapeHtml(descricaoEspecialidade(profissional)) + '</td>' +
                '<td><div class="acoes-tabela">' +
                    '<button type="button" class="btn-acao btn-ver" data-acao="ver" data-registro="' + Api.escapeHtml(profissional.registro) + '">Ver</button>' +
                    '<button type="button" class="btn-acao btn-editar" data-acao="editar" data-registro="' + Api.escapeHtml(profissional.registro) + '">Editar</button>' +
                    '<button type="button" class="btn-acao btn-excluir" data-acao="excluir" data-registro="' + Api.escapeHtml(profissional.registro) + '">Excluir</button>' +
                '</div></td>';
            corpo.appendChild(tr);
        });
    }

    function atualizarFiltrosCondicionais() {
        const categoria = el('filtro-categoria').value;
        const campoEspecialidade = el('filtro-especialidade');
        const campoArea = el('filtro-area');

        campoEspecialidade.classList.toggle('oculto', categoria !== 'ESPECIALISTA');
        campoArea.classList.toggle('oculto', categoria !== 'CIRURGIAO');

        if (categoria !== 'ESPECIALISTA') {
            campoEspecialidade.value = '';
        }

        if (categoria !== 'CIRURGIAO') {
            campoArea.value = '';
        }
    }

    function montarUrl() {
        const parametros = new URLSearchParams();
        const nome = el('filtro-nome').value.trim();
        const categoria = el('filtro-categoria').value;
        const especialidade = el('filtro-especialidade').value.trim();
        const area = el('filtro-area').value;

        if (nome) {
            parametros.append('nome', nome);
        }

        if (categoria) {
            parametros.append('categoria', categoria);
        }

        if (especialidade && categoria === 'ESPECIALISTA') {
            parametros.append('especialidade', especialidade);
        }

        if (area && categoria === 'CIRURGIAO') {
            parametros.append('area', area);
        }

        const atendimento = parametros.toString();
        return URL_PROFISSIONAIS + (atendimento ? '?' + atendimento : '');
    }

    async function carregar() {
        try {
            profissionais = (await Api.get(montarUrl())) || [];
            renderizar(filtrarPorRegistro(profissionais));
        } catch (erro) {
            Api.mostrarMensagem(MSG_PAGINA, erro.message, 'erro');
        }
    }

    function aplicarFiltro() {
        carregar();
    }

    function agendarFiltro() {
        clearTimeout(timerFiltro);
        timerFiltro = setTimeout(aplicarFiltro, 300);
    }

    async function buscarProfissional(registro) {
        const encontrado = profissionais.find(function (profissional) {
            return profissional.registro === registro;
        });

        if (encontrado) {
            return encontrado;
        }

        return await Api.get(URL_PROFISSIONAIS + '/' + encodeURIComponent(registro));
    }

    async function tratarAcao(acao, registro) {
        try {
            const profissional = await buscarProfissional(registro);

            if (acao === 'ver') {
                prepararVisualizacaoProfissional(profissional);
            } else if (acao === 'editar') {
                prepararEdicaoProfissional(profissional);
            } else if (acao === 'excluir') {
                if (!window.confirm('Excluir o profissional ' + profissional.nome + '?')) {
                    return;
                }

                await Api.send(URL_PROFISSIONAIS + '/' + encodeURIComponent(registro), 'DELETE');
                Api.mostrarMensagem(MSG_PAGINA, 'Profissional excluído com sucesso.', 'sucesso');
                aplicarFiltro();
            }
        } catch (erro) {
            Api.mostrarMensagem(MSG_PAGINA, erro.message, 'erro');
        }
    }

    async function salvarProfissional(evento) {
        evento.preventDefault();

        if (modoVisualizacao) {
            return;
        }

        try {
            const dados = coletarProfissional();
            validarProfissional(dados);

            if (registroEmEdicao) {
                await Api.send(URL_PROFISSIONAIS + '/' + encodeURIComponent(registroEmEdicao), 'PUT', dados);
                Api.mostrarMensagem(MSG_PAGINA, 'Profissional atualizado com sucesso.', 'sucesso');
            } else {
                await Api.send(URL_PROFISSIONAIS, 'POST', dados);
                Api.mostrarMensagem(MSG_PAGINA, 'Profissional cadastrado com sucesso.', 'sucesso');
            }

            fecharModalProfissional();
            aplicarFiltro();
        } catch (erro) {
            Api.mostrarMensagem(MSG_MODAL_PROFISSIONAL, erro.message, 'erro');
        }
    }

    async function carregarOpcoesAtendimento() {
        const resultados = await Promise.all([
            Api.get(URL_PACIENTES),
            Api.get(URL_PROFISSIONAIS)
        ]);

        const pacientes = resultados[0] || [];
        const listaProfissionais = resultados[1] || [];

        const selectPaciente = el('cpfPaciente');
        selectPaciente.innerHTML = '<option value="">Paciente</option>';

        pacientes.forEach(function (paciente) {
            selectPaciente.insertAdjacentHTML('beforeend',
                '<option value="' + Api.escapeHtml(paciente.cpf) + '">' +
                    Api.escapeHtml(paciente.nome) + ' — ' + Api.escapeHtml(Api.formatarCpf(paciente.cpf)) +
                '</option>');
        });

        const selectProfissional = el('registroProfissional');
        selectProfissional.innerHTML = '<option value="">Profissional</option>';

        listaProfissionais.forEach(function (profissional) {
            selectProfissional.insertAdjacentHTML('beforeend',
                '<option value="' + Api.escapeHtml(profissional.registro) + '">' +
                    Api.escapeHtml(profissional.nome) + ' (' + Api.escapeHtml(profissional.categoria) + ')' +
                '</option>');
        });
    }

    function atualizarCamposAtendimento() {
        const modalidade = el('modalidade').value;
        const campoEspecialidade = el('especialidadeAtendimento');
        const campoPrioridade = el('prioridade');

        campoEspecialidade.classList.toggle('oculto', modalidade !== 'ESPECIALIZADA');
        campoPrioridade.classList.toggle('oculto', modalidade !== 'EMERGENCIA');

        if (modalidade !== 'ESPECIALIZADA') {
            campoEspecialidade.value = '';
        }

        if (modalidade !== 'EMERGENCIA') {
            campoPrioridade.value = '';
        }
    }

    async function prepararNovoAtendimento() {
        el('form-atendimento').reset();
        atualizarCamposAtendimento();
        Api.limparMensagem(MSG_MODAL_ATENDIMENTO);
        abrirModal('modal-cadastro-atendimento');

        try {
            await carregarOpcoesAtendimento();
        } catch (erro) {
            Api.mostrarMensagem(MSG_MODAL_ATENDIMENTO, erro.message, 'erro');
        }
    }

    async function salvarAtendimento(evento) {
        evento.preventDefault();

        try {
            const modalidade = el('modalidade').value;
            const dados = {
                cpfPaciente: el('cpfPaciente').value,
                registroProfissional: el('registroProfissional').value,
                horario: el('horario').value,
                observacoes: el('obs').value.trim(),
                motivo: el('motivo').value.trim(),
                modalidade: modalidade
            };

            if (!dados.cpfPaciente) {
                throw new Error('Selecione o paciente.');
            }

            if (!dados.registroProfissional) {
                throw new Error('Selecione o profissional.');
            }

            if (!modalidade) {
                throw new Error('Selecione a modalidade do atendimento.');
            }

            if (!dados.horario) {
                throw new Error('Informe o horário do atendimento.');
            }

            if (modalidade === 'ESPECIALIZADA') {
                const especialidade = el('especialidadeAtendimento').value.trim();

                if (!especialidade) {
                    throw new Error('Informe a especialidade do atendimento.');
                }

                dados.especialidade = especialidade;
            }

            if (modalidade === 'EMERGENCIA') {
                const prioridade = el('prioridade').value;

                if (!prioridade) {
                    throw new Error('Informe a prioridade da emergência.');
                }

                dados.prioridade = prioridade;
            }

            await Api.send(URL_ATENDIMENTOS, 'POST', dados);
            fecharModalAtendimento();
            Api.mostrarMensagem(MSG_PAGINA, 'Atendimento agendado com sucesso.', 'sucesso');
        } catch (erro) {
            Api.mostrarMensagem(MSG_MODAL_ATENDIMENTO, erro.message, 'erro');
        }
    }

    function configurarEventos() {
        el('btn-novo-profissional').addEventListener('click', prepararCadastroProfissional);
        el('btn-novo-atendimento').addEventListener('click', prepararNovoAtendimento);

        el('btn-fechar-modal-profissional').addEventListener('click', fecharModalProfissional);
        el('btn-cancelar-modal-profissional').addEventListener('click', fecharModalProfissional);
        el('btn-fechar-modal-atendimento').addEventListener('click', fecharModalAtendimento);
        el('btn-cancelar-modal-atendimento').addEventListener('click', fecharModalAtendimento);

        el('categoria').addEventListener('change', atualizarCamposCondicionais);
        el('modalidade').addEventListener('change', atualizarCamposAtendimento);

        el('form-profissional').addEventListener('submit', salvarProfissional);
        el('form-atendimento').addEventListener('submit', salvarAtendimento);

        document.querySelector('.filtros-profissionais .btn-filtrar').addEventListener('click', aplicarFiltro);
        el('filtro-nome').addEventListener('input', agendarFiltro);
        el('filtro-especialidade').addEventListener('input', agendarFiltro);
        el('filtro-categoria').addEventListener('change', function () {
            atualizarFiltrosCondicionais();
            aplicarFiltro();
        });
        el('filtro-area').addEventListener('change', aplicarFiltro);
        el('filtro-registro').addEventListener('input', function () {
            renderizar(filtrarPorRegistro(profissionais));
        });

        el('corpo-profissionais').addEventListener('click', function (evento) {
            const botao = evento.target.closest('button[data-acao]');

            if (!botao) {
                return;
            }

            tratarAcao(botao.dataset.acao, botao.dataset.registro);
        });

        const modalProfissional = el('modal-cadastro-profissional');
        modalProfissional.addEventListener('click', function (evento) {
            if (evento.target === modalProfissional) {
                fecharModalProfissional();
            }
        });

        const modalAtendimento = el('modal-cadastro-atendimento');
        modalAtendimento.addEventListener('click', function (evento) {
            if (evento.target === modalAtendimento) {
                fecharModalAtendimento();
            }
        });

        document.addEventListener('keydown', function (evento) {
            if (evento.key !== 'Escape') {
                return;
            }

            if (modalProfissional.classList.contains('aberto')) {
                fecharModalProfissional();
            }

            if (modalAtendimento.classList.contains('aberto')) {
                fecharModalAtendimento();
            }
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        configurarEventos();
        atualizarFiltrosCondicionais();
        carregar();
    });
})();
