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
