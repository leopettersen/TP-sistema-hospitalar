# API REST — Portões do Céu (Sprint 2)

Base URL: `/api`. Os endpoints retornam JSON e erros no formato Problem Details.

## Pacientes
- `GET /pacientes?nome=maria&cpf=123` — lista e filtra por nome e/ou CPF (busca parcial; CPF aceita apenas dígitos).
- `GET /pacientes/{cpf}` — consulta por CPF.
- `POST /pacientes` — cadastra paciente.
- `PUT /pacientes/{cpf}` — atualiza dados sem permitir troca do CPF.
- `DELETE /pacientes/{cpf}` — remove paciente; bloqueado se houver internação ativa ou vínculo referencial.

Exemplo de corpo: `{"cpf":"12345678901","nome":"Maria Silva","dataNascimento":"1990-05-10","telefone":"31999999999","endereco":"Rua A, 10","email":"maria@example.com"}`.

## Profissionais
- `GET /profissionais?nome=ana&categoria=ESPECIALISTA&especialidade=cardio&area=CARDIACA` — lista e filtra por nome, categoria (`CLINICO`, `ESPECIALISTA`, `CIRURGIAO`), especialidade (parcial) e/ou área cirúrgica (`TipoCirurgia`). Todos os parâmetros são opcionais.
- `GET /profissionais/especialidade/{especialidade}` — busca especialistas por área.
- `GET /profissionais/cirurgioes/area/{area}` — busca cirurgiões por área cirúrgica.
- `GET /profissionais/{registro}` — consulta por registro.
- `POST /profissionais` — cadastra `CLINICO`, `ESPECIALISTA` ou `CIRURGIAO`.
- `PUT /profissionais/{registro}` — atualiza sem trocar registro/categoria.
- `DELETE /profissionais/{registro}` — remove se não houver restrição referencial no banco.

Para especialista, informe `especialidade`; para cirurgião, informe `areaCirurgica` (enum `TipoCirurgia`).

## Consultas e emergências
- `GET /consultas` — lista consultas e emergências, ordenadas por horário.
- `GET /consultas?status=AGENDADA&modalidade=ROTINA&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&cpfPaciente=12345678901&registroProfissional=CRM12345` — filtra por status, modalidade (`ROTINA`, `ESPECIALIZADA`, `EMERGENCIA`), período (inclusivo), paciente e profissional. O filtro `status` vale apenas para consultas; emergências usam `estagioEmergencia`.
- `GET /consultas/{id}` — consulta registro.
- `POST /consultas` — cria modalidade `ROTINA`, `ESPECIALIZADA` ou `EMERGENCIA`.
- `PATCH /consultas/{id}/status` — recebe `{"acao":"CONFIRMAR"}`, `INICIAR`, `CONCLUIR`, `CANCELAR` ou `NAO_COMPARECEU` conforme modalidade e regras de transição.

Rotina exige profissional `CLINICO`; especializada exige `ESPECIALISTA` e especialidade compatível; emergência exige prioridade `BAIXA`, `MODERADA`, `ALTA` ou `CRITICA`.

## Quartos
- `GET /quartos?situacao=LIVRE&tipo=UTI&andar=2&disponivel=true` — lista e filtra por situação, tipo, andar e disponibilidade (quarto com leito livre e situação `LIVRE`/`OCUPADO`).
- `GET /quartos/disponiveis?tipo=UTI` — lista quartos com leitos livres, inclusive parcialmente ocupados.
- `GET /quartos/{numero}` — consulta quarto.
- `POST /quartos` — cadastra quarto.
- `PUT /quartos/{numero}` — atualiza capacidade, tipo, situação e andar.
- `DELETE /quartos/{numero}` — remove apenas sem internações vinculadas.
- `PATCH /quartos/{numero}/concluir-limpeza`, `/iniciar-manutencao` e `/concluir-manutencao` — controla disponibilidade.

## Internações
- `POST /internacoes` — interna paciente em quarto disponível.
- `GET /internacoes?ativa=true&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&numeroQuarto=202&cpfPaciente=12345678901` — lista e filtra. `ativa` tem padrão `true` (internações ativas); use `false` para altas. `de`/`ate` filtram pela data de entrada.
- `GET /internacoes/{id}` e `GET /internacoes/paciente/{cpf}` — consulta.
- `PATCH /internacoes/{id}/alta` — recebe `{"dataAlta":"2026-11-10T14:30:00"}`.
- `PATCH /internacoes/{id}/quarto` — recebe `{"novoNumeroQuarto":202}`.

A ocupação respeita a capacidade do quarto; ao sair o último paciente, o quarto passa para `EM_LIMPEZA`, e só volta a `LIVRE` após concluir a limpeza.

## Procedimentos cirúrgicos
- `GET /procedimentos` — lista procedimentos, ordenados por data prevista.
- `GET /procedimentos?status=AGENDADO&tipoCirurgia=ORTOPEDICA&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&cpfPaciente=12345678901&registroCirurgiao=CRM12345` — filtra por status, tipo, período (inclusivo), paciente e cirurgião.
- `GET /procedimentos/{id}` — consulta procedimento por ID.
- `GET /procedimentos/paciente/{cpf}` — lista procedimentos do paciente.
- `POST /procedimentos` — agenda procedimento cirúrgico.
- `PATCH /procedimentos/{id}/status` — recebe `{"acao":"INICIAR"}`, `CONCLUIR` ou `CANCELAR`.

Exemplo de corpo: `{"cpfPaciente":"12345678901","registroCirurgiao":"CRM12345","descricao":"Artroscopia do joelho","tipoCirurgia":"ORTOPEDICA","dataHoraPrevista":"2026-12-15T08:30:00","salaCirurgica":2,"duracaoMinutos":90,"observacoes":"Jejum de 8h"}`.

O profissional informado deve ser um cirurgião e a `tipoCirurgia` deve corresponder à área cirúrgica dele. Transições válidas: `AGENDADO → EM_ANDAMENTO` (`INICIAR`), `EM_ANDAMENTO → CONCLUIDO` (`CONCLUIR`) e `AGENDADO → CANCELADO` (`CANCELAR`).

## Indicadores
- `GET /indicadores?de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59` — retorna contagens agregadas para o dashboard. `de`/`ate` são opcionais e filtram consultas, emergências, procedimentos e internações pelo horário de entrada.
- Campos: `pacientes`, `profissionais`, `profissionaisPorCategoria`, `consultasAgendadas` (AGENDADA + CONFIRMADA), `consultasPorStatus`, `emergenciasPorEstagio`, `internacoesAtivas`, `quartosPorSituacao`, `quartosDisponiveis`, `leitosDisponiveis`, `procedimentosPorStatus` e `proximasConsultas` (até 5, de agora em diante).

Exemplo de resposta:
```json
{
  "pacientes": 34,
  "profissionais": 12,
  "profissionaisPorCategoria": { "CLINICO": 5, "ESPECIALISTA": 4, "CIRURGIAO": 3 },
  "consultasAgendadas": 20,
  "consultasPorStatus": { "AGENDADA": 15, "CONFIRMADA": 5, "CONCLUIDA": 8 },
  "emergenciasPorEstagio": { "AGUARDANDO": 2, "INICIADO": 1 },
  "internacoesAtivas": 5,
  "quartosPorSituacao": { "LIVRE": 10, "OCUPADO": 4, "EM_LIMPEZA": 1 },
  "quartosDisponiveis": 12,
  "leitosDisponiveis": 18,
  "procedimentosPorStatus": { "AGENDADO": 3, "CONCLUIDO": 7 },
  "proximasConsultas": []
}
```

## Observações
- Datas são enviadas em ISO-8601 (`yyyy-MM-dd` ou `yyyy-MM-dd'T'HH:mm:ss`).
- Os enums devem ser enviados com os nomes exatos declarados no código.


## Interface web (Sprint 2)
- `/quartos` — consulta quartos, filtra por tipo/situação/andar, registra internações, alta, transferência, limpeza e manutenção.
- `/procedimentos` — agenda procedimentos cirúrgicos e permite filtrar por status/tipo e executar transições.
- `/atendimentos` — lista consultas e emergências, filtra por modalidade/status/CPF e permite atualizar o status/estágio.
- `/profissionais` — mantém o formulário existente para cadastro de profissionais e criação de consultas/emergências.
