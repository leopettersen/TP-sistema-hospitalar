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

## Atendimentos (consultas e emergências)
Os endpoints unificam consultas (`ROTINA`, `ESPECIALIZADA`) e emergências (`EMERGENCIA`) em `/api/atendimentos`.

- `GET /atendimentos` — lista atendimentos, ordenados por horário por padrão.
- `GET /atendimentos?status=AGENDADO&modalidade=ROTINA&estagio=AGUARDANDO&ordenarPor=prioridade&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&cpfPaciente=12345678901&registroProfissional=CRM12345` — todos os parâmetros são opcionais:
  - `status`: situação do atendimento (enum `Situacao`, ver abaixo). Vale para consultas; emergências não usam este filtro.
  - `modalidade`: `ROTINA`, `ESPECIALIZADA` ou `EMERGENCIA`.
  - `estagio`: estágio de emergência (`AGUARDANDO`, `INICIADO`, `CONCLUIDO`). Vale só para emergências.
  - `ordenarPor`: `prioridade` ordena as emergências da mais crítica para a menos crítica. Sem o parâmetro, a ordenação é por horário.
  - `de` / `ate`: período inclusivo, em ISO-8601.
  - `cpfPaciente` e `registroProfissional`: filtram por paciente e profissional.
- `GET /atendimentos/{id}` — consulta um atendimento pelo ID (UUID).
- `POST /atendimentos` — cria um atendimento (ver corpo abaixo).
- `PATCH /atendimentos/{id}/status` — executa uma transição, recebendo `{"acao":"..."}`.

Corpo do `POST` (campos de uma consulta de rotina):
`{"cpfPaciente":"12345678901","registroProfissional":"CRM12345","horario":"2026-12-10T10:00:00","modalidade":"ROTINA","motivo":"Retorno de pressão alta","observacoes":"Trazer exames"}`

Campos por modalidade:
- `ROTINA`: exige profissional da categoria `CLINICO`; `motivo` é opcional.
- `ESPECIALIZADA`: exige profissional da categoria `ESPECIALISTA` e a `especialidade` compatível.
- `EMERGENCIA`: `prioridade` é obrigatória (`BAIXA`, `MODERADA`, `ALTA` ou `CRITICA`) e o profissional é opcional.

Ações de `PATCH /atendimentos/{id}/status`:
- Consultas: `CONFIRMAR` (AGENDADO → CONFIRMADO), `INICIAR` (CONFIRMADO → EM_ANDAMENTO), `CONCLUIR` (EM_ANDAMENTO → CONCLUIDO), `CANCELAR` (AGENDADO ou CONFIRMADO → CANCELADO) e `NAO_COMPARECEU` (CONFIRMADO → NAO_COMPARECEU).
- Emergências: `INICIAR` (AGUARDANDO → INICIADO) e `CONCLUIR` (INICIADO → CONCLUIDO).
Ações fora dessas transições retornam erro.

Valores do enum `Situacao` (status de consultas): `AGENDADO`, `CONFIRMADO`, `EM_ANDAMENTO`, `CONCLUIDO`, `CANCELADO`, `NAO_COMPARECEU`.

Campos da resposta: `id`, `modalidade`, `cpfPaciente`, `nomePaciente`, `registroProfissional`, `nomeProfissional`, `horario`, `observacoes`, `status`, `motivo`, `especialidade`, `prioridade`, `estagioEmergencia`.

## Quartos
- `GET /quartos?situacao=LIVRE&tipo=UTI&andar=2&disponivel=true` — lista e filtra por situação, tipo, andar e disponibilidade (quarto com leito livre e situação `LIVRE`/`OCUPADO`).
- `GET /quartos/disponiveis?tipo=UTI` — lista quartos com leitos livres, inclusive parcialmente ocupados.
- `GET /quartos/{numero}` — consulta quarto.
- `POST /quartos` — cadastra quarto. Corpo: `{"numero":201,"capacidadeMaxima":2,"tipoQuarto":"ENFERMARIA","situacao":"LIVRE","andar":2}`.
- `PUT /quartos/{numero}` — atualiza capacidade, tipo, situação e andar. O `numero` do corpo deve ser igual ao da URL. Quarto com pacientes internados não pode ser marcado como `LIVRE` nem `EM_LIMPEZA`/`MANUTENCAO`, e `OCUPADO` nunca é escolhido manualmente (é derivado das internações).
- Enums: `tipoQuarto` = `ENFERMARIA`, `APARTAMENTO`, `UTI`; `situacao` = `LIVRE`, `OCUPADO`, `EM_LIMPEZA`, `MANUTENCAO`.
- `DELETE /quartos/{numero}` — remove apenas sem internações vinculadas.
- `PATCH /quartos/{numero}/concluir-limpeza`, `/iniciar-manutencao` e `/concluir-manutencao` — controla disponibilidade.

## Internações
- `POST /internacoes` — interna paciente em quarto com leito livre. Corpo: `{"cpfPaciente":"12345678901","registroProfissional":"CRM12345","numeroQuarto":202,"altaPrevista":"2026-12-20","observacoes":"Pós-operatório"}`. Todos os campos são obrigatórios, exceto `observacoes`. `registroProfissional` é o profissional responsável pela internação e precisa existir no cadastro. `altaPrevista` deve ser hoje ou uma data futura, e o paciente não pode ter outra internação ativa.
- `GET /internacoes?ativa=true&de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59&numeroQuarto=202&cpfPaciente=12345678901` — lista e filtra. `ativa` tem padrão `true` (internações ativas); use `false` para altas. `de`/`ate` filtram pela data de entrada.
- `GET /internacoes/{id}` — consulta uma internação pelo ID.
- `GET /internacoes/paciente/{cpf}` — lista as internações ativas do paciente.
- `GET /internacoes/paciente/{cpf}/historico` — lista todas as internações do paciente, ativas e finalizadas.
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
- `GET /indicadores?de=2026-12-01T00:00:00&ate=2026-12-31T23:59:59` — retorna contagens agregadas para o dashboard. `de` e `ate` são opcionais e filtram atendimentos, procedimentos e internações pelo horário de entrada.
- Campos: `pacientes`, `profissionais`, `profissionaisPorCategoria`, `atendimentosAgendados`, `atendimentosRealizados`, `atendimentosPorStatus`, `atendimentosPorModalidade`, `atendimentosPorProfissional`, `emergenciasPorEstagio`, `internacoesAtivas`, `quartosPorSituacao`, `quartosDisponiveis`, `quartosOcupados`, `leitosDisponiveis`, `procedimentosPorStatus` e `proximosAtendimentos` (até 5, a partir de agora).

Exemplo de resposta:
```json
{
  "pacientes": 34,
  "profissionais": 12,
  "profissionaisPorCategoria": { "CLINICO": 5, "ESPECIALISTA": 4, "CIRURGIAO": 3 },
  "atendimentosAgendados": 20,
  "atendimentosRealizados": 8,
  "atendimentosPorStatus": { "AGENDADO": 15, "CONFIRMADO": 5, "CONCLUIDO": 8 },
  "atendimentosPorModalidade": { "ROTINA": 14, "ESPECIALIZADA": 6, "EMERGENCIA": 3 },
  "atendimentosPorProfissional": { "CRM12345": 9 },
  "emergenciasPorEstagio": { "AGUARDANDO": 2, "INICIADO": 1 },
  "internacoesAtivas": 5,
  "quartosPorSituacao": { "LIVRE": 10, "OCUPADO": 4, "EM_LIMPEZA": 1 },
  "quartosDisponiveis": 12,
  "quartosOcupados": 4,
  "leitosDisponiveis": 18,
  "procedimentosPorStatus": { "AGENDADO": 3, "CONCLUIDO": 7 },
  "proximosAtendimentos": []
}
```

## Observações
- Datas são enviadas em ISO-8601 (`yyyy-MM-dd` ou `yyyy-MM-dd'T'HH:mm:ss`).
- Os enums devem ser enviados com os nomes exatos declarados no código.
- Erros de regra de negócio e de validação retornam Problem Details com `detail` explicando o motivo. Conflito com vínculos existentes (por exemplo, excluir paciente com internações) retorna `409 Conflict`.


## Interface web (Sprint 2)
- `/quartos` — consulta quartos, filtra por tipo/situação/andar, registra internações, alta, transferência, limpeza e manutenção.
- `/procedimentos` — agenda procedimentos cirúrgicos e permite filtrar por status/tipo e executar transições.
- `/atendimentos` — lista consultas e emergências, filtra por modalidade/status/CPF e permite atualizar o status/estágio.
- `/profissionais` — mantém o formulário existente para cadastro de profissionais e criação de consultas/emergências.
