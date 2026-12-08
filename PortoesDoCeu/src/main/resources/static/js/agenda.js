(function () {
    const URL_ATENDIMENTOS = '/api/atendimentos';
    const MSG = 'mensagem-agenda';
    const HORARIOS_PADRAO = ['08:00', '08:40', '09:20', '10:00', '10:40', '11:20'];
    const STATUS_IGNORADOS = ['CANCELADO', 'NAO_COMPARECEU'];

    let atendimentos = [];
    let inicioSemana = inicioDaSemana(new Date());

    function el(id) {
        return document.getElementById(id);
    }

    function inicioDaSemana(data) {
        const resultado = new Date(data.getFullYear(), data.getMonth(), data.getDate());
        resultado.setDate(resultado.getDate() - resultado.getDay());
        return resultado;
    }

    function adicionarDias(data, dias) {
        const resultado = new Date(data.getFullYear(), data.getMonth(), data.getDate());
        resultado.setDate(resultado.getDate() + dias);
        return resultado;
    }

    function mesmoDia(a, b) {
        return a.getFullYear() === b.getFullYear()
            && a.getMonth() === b.getMonth()
            && a.getDate() === b.getDate();
    }

    function formatarData(data) {
        return String(data.getDate()).padStart(2, '0') + '/' + String(data.getMonth() + 1).padStart(2, '0');
    }

    function formatarHora(data) {
        return String(data.getHours()).padStart(2, '0') + ':' + String(data.getMinutes()).padStart(2, '0');
    }

    function formatarIsoLocal(data) {
        const p = function (valor) { return String(valor).padStart(2, '0'); };

        return data.getFullYear() + '-' + p(data.getMonth() + 1) + '-' + p(data.getDate()) +
            'T' + p(data.getHours()) + ':' + p(data.getMinutes()) + ':' + p(data.getSeconds());
    }

    function montarUrl() {
        const fim = adicionarDias(inicioSemana, 6);
        fim.setHours(23, 59, 59, 0);

        const registro = el('filtro-profissional').value;

        return URL_ATENDIMENTOS +
            '?de=' + encodeURIComponent(formatarIsoLocal(inicioSemana)) +
            '&ate=' + encodeURIComponent(formatarIsoLocal(fim)) +
            (registro ? '&registroProfissional=' + encodeURIComponent(registro) : '');
    }

    function interpretarHorario(valor) {
        if (!valor) {
            return null;
        }

        const data = new Date(valor);
        return isNaN(data.getTime()) ? null : data;
    }

    function atendimentosDaSemana() {
        const fim = adicionarDias(inicioSemana, 7);

        return atendimentos
            .filter(function (atendimento) {
                if (STATUS_IGNORADOS.indexOf(atendimento.status) >= 0) {
                    return false;
                }

                const data = interpretarHorario(atendimento.horario);
                return data != null && data >= inicioSemana && data < fim;
            })
            .map(function (atendimento) {
                return { atendimento: atendimento, data: interpretarHorario(atendimento.horario) };
            });
    }

    function criarConteudoCelula(itens) {
        return itens.map(function (item) {
            const atendimento = item.atendimento;
            const concluida = atendimento.status === 'CONCLUIDO';
            const titulo = (atendimento.modalidade || 'ATENDIMENTO') + (atendimento.status ? ' - ' + atendimento.status : '');

            return '<span class="atendimento-agenda' + (concluida ? ' concluida' : '') + '" title="' + Api.escapeHtml(titulo) + '">' +
                Api.escapeHtml(atendimento.nomePaciente || 'Paciente') +
                (atendimento.nomeProfissional
                    ? '<span class="profissional">' + Api.escapeHtml(atendimento.nomeProfissional) + '</span>'
                    : '') +
                '</span>';
        }).join('');
    }

    function renderizar() {
        el('periodo-semana').textContent =
            'Dias ' + formatarData(inicioSemana) + ' - ' + formatarData(adicionarDias(inicioSemana, 6));

        const lista = atendimentosDaSemana();
        const horarios = HORARIOS_PADRAO.slice();

        lista.forEach(function (item) {
            const hora = formatarHora(item.data);

            if (horarios.indexOf(hora) < 0) {
                horarios.push(hora);
            }
        });

        horarios.sort();

        const corpo = el('corpo-agenda');
        corpo.innerHTML = '';

        horarios.forEach(function (hora) {
            const tr = document.createElement('tr');
            let html = '<td class="horario">' + Api.escapeHtml(hora) + '</td>';

            for (let dia = 0; dia < 7; dia++) {
                const diaData = adicionarDias(inicioSemana, dia);
                const itens = lista.filter(function (item) {
                    return mesmoDia(item.data, diaData) && formatarHora(item.data) === hora;
                });

                html += '<td>' + criarConteudoCelula(itens) + '</td>';
            }

            tr.innerHTML = html;
            corpo.appendChild(tr);
        });
    }

    async function carregar() {
        try {
            atendimentos = (await Api.get(montarUrl())) || [];
            Api.limparMensagem(MSG);
            renderizar();
        } catch (erro) {
            Api.mostrarMensagem(MSG, erro.message, 'erro');
        }
    }

    async function carregarProfissionais() {
        try {
            const lista = (await Api.get('/api/profissionais')) || [];
            const select = el('filtro-profissional');

            lista.forEach(function (profissional) {
                const opcao = document.createElement('option');
                opcao.value = profissional.registro;
                opcao.textContent = profissional.nome;
                select.appendChild(opcao);
            });
        } catch (erro) {
            Api.mostrarMensagem(MSG, erro.message, 'erro');
        }
    }

    function configurarEventos() {
        el('filtro-profissional').addEventListener('change', carregar);

        el('semana-anterior').addEventListener('click', function (evento) {
            evento.preventDefault();
            inicioSemana = adicionarDias(inicioSemana, -7);
            carregar();
        });

        el('semana-seguinte').addEventListener('click', function (evento) {
            evento.preventDefault();
            inicioSemana = adicionarDias(inicioSemana, 7);
            carregar();
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        configurarEventos();
        carregarProfissionais();
        carregar();
    });
})();
