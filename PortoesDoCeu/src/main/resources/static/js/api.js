(function () {
    class ApiError extends Error {
        constructor(status, message) {
            super(message);
            this.name = 'ApiError';
            this.status = status;
        }
    }

    function montarMensagem(data) {
        if (!data) {
            return null;
        }

        let mensagem = data.detail || data.title || data.message || '';

        if (data.erros && typeof data.erros === 'object') {
            const detalhes = Object.entries(data.erros)
                .map(function (par) { return par[0] + ': ' + par[1]; });

            if (detalhes.length) {
                mensagem += (mensagem ? ' — ' : '') + detalhes.join('; ');
            }
        }

        return mensagem || null;
    }

    async function tratarResposta(response) {
        let data = null;
        const contentType = response.headers.get('Content-Type') || '';

        if (contentType.indexOf('json') >= 0) {
            try {
                data = await response.json();
            } catch (erro) {
                data = null;
            }
        }

        if (!response.ok) {
            throw new ApiError(response.status, montarMensagem(data) || ('Erro ' + response.status));
        }

        return data;
    }

    const Api = {
        ApiError: ApiError,

        async get(url) {
            const response = await fetch(url, {
                headers: { Accept: 'application/json' }
            });
            return tratarResposta(response);
        },

        async send(url, method, body) {
            const response = await fetch(url, {
                method: method,
                headers: {
                    'Content-Type': 'application/json',
                    Accept: 'application/json'
                },
                body: body == null ? undefined : JSON.stringify(body)
            });
            return tratarResposta(response);
        },

        escapeHtml(value) {
            if (value == null) {
                return '';
            }

            return String(value)
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;')
                .replace(/'/g, '&#39;');
        },

        normalizarCpf(value) {
            return (value || '').replace(/\D/g, '');
        },

        formatarCpf(value) {
            const numeros = Api.normalizarCpf(value);

            if (numeros.length !== 11) {
                return value || '';
            }

            return numeros.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4');
        },

        pad(numero) {
            return String(numero).padStart(2, '0');
        },

        // Valor no formato de <input type="datetime-local">, no fuso LOCAL.
        // Não use toISOString(): ele devolve UTC e, no Brasil, fica 3h no futuro.
        paraInputLocal(data) {
            const d = data || new Date();
            return d.getFullYear() + '-' + Api.pad(d.getMonth() + 1) + '-' + Api.pad(d.getDate()) +
                'T' + Api.pad(d.getHours()) + ':' + Api.pad(d.getMinutes());
        },

        // Valor no formato de <input type="date">, no fuso LOCAL.
        paraInputData(data) {
            const d = data || new Date();
            return d.getFullYear() + '-' + Api.pad(d.getMonth() + 1) + '-' + Api.pad(d.getDate());
        },

        // LocalDateTime da API ("2026-12-10T10:00:00") -> "10/12/2026 10:00".
        formatarDataHora(valor) {
            if (!valor) {
                return '-';
            }

            const d = new Date(valor);

            if (isNaN(d.getTime())) {
                return valor;
            }

            return Api.pad(d.getDate()) + '/' + Api.pad(d.getMonth() + 1) + '/' + d.getFullYear() +
                ' ' + Api.pad(d.getHours()) + ':' + Api.pad(d.getMinutes());
        },

        // LocalDate da API ("2026-12-10") -> "10/12/2026" (sem passar por Date, evita deslocar o dia).
        formatarData(valor) {
            if (!valor) {
                return '-';
            }

            const partes = String(valor).split('-');
            return partes.length === 3 ? partes[2] + '/' + partes[1] + '/' + partes[0] : valor;
        },

        // Preenche um <select> a partir de uma lista.
        preencherSelect(select, itens, valor, rotulo, textoVazio) {
            const vazio = textoVazio == null ? 'Selecione' : textoVazio;

            select.innerHTML = '<option value="">' + Api.escapeHtml(vazio) + '</option>' +
                itens.map(function (item) {
                    return '<option value="' + Api.escapeHtml(valor(item)) + '">' +
                        Api.escapeHtml(rotulo(item)) + '</option>';
                }).join('');
        },

        mostrarMensagem(elemento, texto, tipo) {
            const alvo = typeof elemento === 'string'
                ? document.getElementById(elemento)
                : elemento;

            if (!alvo) {
                return;
            }

            alvo.textContent = texto || '';
            alvo.classList.remove('sucesso', 'erro');

            if (tipo) {
                alvo.classList.add(tipo);
            }

            alvo.classList.toggle('oculto', !texto);
        },

        limparMensagem(elemento) {
            Api.mostrarMensagem(elemento, '', null);
        }
    };

    window.Api = Api;
})();
