import { createFileRoute, Link, notFound, useNavigate, useRouter } from "@tanstack/react-router";
import { AnimatePresence, motion } from "motion/react";
import { useState } from "react";
import {
  AlertTriangle,
  ArrowLeft,
  Building2,
  CheckCircle2,
  ClipboardCheck,
  Droplet,
  Loader2,
  MessageSquare,
  PackageCheck,
  Thermometer,
  Truck,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { AppShell } from "@/components/app-shell";
import {
  EstadoErro,
  EstadoVazio,
  GrupoOpcoes,
  PageHeader,
  Panel,
  PrioridadeBadge,
  SkeletonPagina,
  StatusBadge,
  fadeUp,
} from "@/components/ui-kit";
import {
  aceitarSolicitacao,
  listarBolsasDaSolicitacao,
  listarCompativeisDaSolicitacao,
  obterSolicitacao,
  recusarSolicitacao,
  reservarBolsas,
} from "@/lib/api";
import type { BolsaDoEstoque } from "@/lib/adapters/transporte";
import {
  ehTipoEscasso,
  formatarData,
  formatarDataHora,
  limitesTemperatura,
  motivosRecusa,
  tiposCompativeis,
} from "@/lib/data";
import { cn } from "@/lib/utils";

// Fluxo do hemocentro (HU05 + HU06), na mesma ordem do back:
// Pendente (vê o estoque compatível) -> aceitar só se o estoque cobre o volume (#65)
// -> escolher bolsas -> reservar (ALOCADA = "Em separação") -> planejar e despachar (HU07/HU08).
export const Route = createFileRoute("/hemocentro/solicitacoes/$id")({
  head: () => ({
    meta: [
      { title: "Análise da solicitação — HemoTrack" },
      {
        name: "description",
        content:
          "Analise a solicitação, selecione as bolsas compatíveis do estoque e aprove ou recuse o atendimento.",
      },
      { property: "og:title", content: "Análise da solicitação — HemoTrack" },
      {
        property: "og:description",
        content: "Compatibilidade, estoque disponível e decisão de atendimento.",
      },
    ],
  }),
  loader: async ({ params }) => {
    const solicitacao = await obterSolicitacao(params.id);
    if (!solicitacao) throw notFound();

    // pendente ou aceita: mostra o estoque compatível (FEFO, vem ordenado do back).
    // Pendente: para decidir se aceita (#65). Aceita: para escolher as bolsas.
    let compativeis: BolsaDoEstoque[] = [];
    if (solicitacao.status === "Pendente" || solicitacao.status === "Aceita") {
      compativeis = await listarCompativeisDaSolicitacao(solicitacao.id);
    }

    // já separada ou adiante: mostra as bolsas reservadas
    let reservadas: BolsaDoEstoque[] = [];
    if (["Em separação", "Em transporte", "Entregue"].includes(solicitacao.status)) {
      reservadas = await listarBolsasDaSolicitacao(solicitacao.id);
    }

    return { solicitacao, compativeis, reservadas };
  },
  pendingComponent: () => (
    <AppShell role="hemocentro">
      <SkeletonPagina />
    </AppShell>
  ),
  errorComponent: ({ error, reset }) => (
    <AppShell role="hemocentro">
      <EstadoErro erro={error} aoTentarDeNovo={reset} />
    </AppShell>
  ),
  component: AnaliseSolicitacao,
});

function AnaliseSolicitacao() {
  const { solicitacao: sol, compativeis, reservadas } = Route.useLoaderData();
  const navigate = useNavigate();
  const router = useRouter();
  const aceitos = tiposCompativeis(sol.componente, sol.tipoSanguineo);
  const limite = limitesTemperatura[sol.componente];

  const [selecionadas, setSelecionadas] = useState<number[]>([]);
  const [decisao, setDecisao] = useState<"recusada" | null>(null);
  const [motivo, setMotivo] = useState(motivosRecusa[0] ?? "");
  const [processando, setProcessando] = useState(false);

  const pendente = sol.status === "Pendente";
  const escolhendo = sol.status === "Aceita";
  const separada = sol.status === "Em separação";

  // #65: soma em mL das bolsas compatíveis, a mesma conta que o back faz no aceite
  let volumeDisponivel = 0;
  for (const b of compativeis) {
    volumeDisponivel += b.volumeMl;
  }
  const estoqueCobre = sol.volumeMl === undefined || volumeDisponivel >= sol.volumeMl;

  const completa = selecionadas.length === sol.quantidade;
  const faltam = sol.quantidade - selecionadas.length;

  const bolsasSelecionadas = compativeis.filter((b) => selecionadas.includes(b.id));
  const escassasUsadas = bolsasSelecionadas.filter((b) =>
    ehTipoEscasso(b.tipoSanguineo, sol.tipoSanguineo),
  );
  const resumoTipos = Object.entries(
    bolsasSelecionadas.reduce<Record<string, number>>((acc, b) => {
      acc[b.tipoSanguineo] = (acc[b.tipoSanguineo] ?? 0) + 1;
      return acc;
    }, {}),
  );

  // a lista mostrada: estoque compatível (Pendente/Aceita) ou as já reservadas (Em separação em diante)
  const lista = pendente || escolhendo ? compativeis : reservadas;

  function alternar(id: number) {
    setSelecionadas((prev) => {
      if (prev.includes(id)) return prev.filter((c) => c !== id);
      // Nunca deixa separar mais bolsas do que o pedido.
      if (prev.length >= sol.quantidade) {
        toast.warning(`A solicitação pede ${sol.quantidade} bolsa(s)`, {
          description: "Desmarque uma bolsa antes de escolher outra.",
        });
        return prev;
      }
      return [...prev, id];
    });
  }

  async function executar(acao: () => Promise<void>, erroTitulo: string) {
    setProcessando(true);
    try {
      await acao();
      await router.invalidate(); // recarrega a solicitação com o status novo
    } catch (e) {
      toast.error(erroTitulo, {
        description: e instanceof Error ? e.message : "Erro inesperado.",
      });
    } finally {
      setProcessando(false);
    }
  }

  function aceitar() {
    void executar(async () => {
      await aceitarSolicitacao(sol.id);
      toast.success(`${sol.id} aceita`, {
        description: "Agora escolha as bolsas compatíveis do estoque.",
      });
    }, "Não foi possível aceitar");
  }

  function reservar() {
    void executar(async () => {
      await reservarBolsas(sol.id, selecionadas);
      setSelecionadas([]);
      toast.success(`${selecionadas.length} bolsa(s) reservadas`, {
        description: "A remessa está em separação. Planeje o despacho.",
      });
    }, "Não foi possível reservar as bolsas");
  }

  function recusar() {
    void executar(async () => {
      await recusarSolicitacao(sol.id, motivo);
      setDecisao(null);
      toast.success(`${sol.id} recusada`, { description: `Motivo informado: ${motivo}` });
    }, "Não foi possível recusar");
  }

  const descricaoLista = pendente
    ? `${compativeis.length} bolsa(s) · ${volumeDisponivel} de ${sol.volumeMl ?? "?"} mL pedidos · tipos aceitos para ${sol.tipoSanguineo}: ${aceitos.join(", ")}`
    : escolhendo
      ? `${compativeis.length} bolsa(s) livres de ${sol.componente.toLowerCase()} · tipos aceitos para ${sol.tipoSanguineo}: ${aceitos.join(", ")}`
      : lista.length > 0
        ? `${lista.length} bolsa(s) reservadas para esta solicitação`
        : `Tipos aceitos para ${sol.tipoSanguineo}: ${aceitos.join(", ")}`;

  return (
    <AppShell role="hemocentro">
      <Link
        to="/hemocentro/solicitacoes"
        className="inline-flex items-center gap-2 text-sm font-medium text-muted-foreground transition-colors hover:text-primary"
      >
        <ArrowLeft className="size-4" aria-hidden="true" /> Solicitações recebidas
      </Link>

      <PageHeader
        title={`Análise · ${sol.id}`}
        subtitle={`${sol.hospital} · recebida em ${formatarDataHora(sol.criadaEm)}`}
        actions={
          <div className="flex items-center gap-2">
            <PrioridadeBadge prioridade={sol.prioridade} />
            <StatusBadge status={sol.status} />
          </div>
        }
      />

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <Panel title="Dados do pedido" description="Informações enviadas pelo hospital">
            <dl className="grid gap-4 p-5 sm:grid-cols-2">
              {[
                { label: "Hemocomponente", value: sol.componente },
                { label: "Tipo sanguíneo", value: sol.tipoSanguineo },
                { label: "Quantidade", value: `${sol.quantidade} bolsa(s)` },
                { label: "Prioridade", value: sol.prioridade },
                { label: "Hospital solicitante", value: sol.hospital },
                { label: "Hemocentro responsável", value: sol.hemocentro || "—" },
              ].map((item) => (
                <div key={item.label} className="rounded-xl border border-border bg-background p-4">
                  <dt className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                    {item.label}
                  </dt>
                  <dd className="mt-1 text-sm font-semibold">{item.value}</dd>
                </div>
              ))}
            </dl>
            <div className="flex gap-3 border-t border-border px-5 py-4">
              <MessageSquare className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
              <p className="text-sm text-muted-foreground">
                {sol.observacoes || "Sem observações."}
              </p>
            </div>
          </Panel>

          <Panel
            title={pendente || escolhendo ? "Bolsas compatíveis em estoque" : "Bolsas da remessa"}
            description={descricaoLista}
            actions={
              pendente || escolhendo ? (
                <span className="rounded-full border border-warning/25 bg-warning-soft px-2.5 py-1 text-xs font-semibold text-warning">
                  Validade mais próxima primeiro (FEFO)
                </span>
              ) : null
            }
          >
            {lista.length === 0 ? (
              <EstadoVazio
                titulo={
                  pendente || escolhendo
                    ? "Nenhuma bolsa compatível disponível"
                    : "Nenhuma bolsa reservada"
                }
                {...(pendente || escolhendo
                  ? {
                      descricao:
                        "Não há estoque compatível e dentro da validade no seu hemocentro agora.",
                    }
                  : {})}
              />
            ) : (
              <ul className="divide-y divide-border">
                {lista.map((b) => {
                  // pendente: só consulta, nenhuma bolsa marcada
                  const ativa = escolhendo ? selecionadas.includes(b.id) : !pendente;
                  const escassa = ehTipoEscasso(b.tipoSanguineo, sol.tipoSanguineo);
                  return (
                    <li key={b.id}>
                      <button
                        type="button"
                        role="checkbox"
                        aria-checked={ativa}
                        disabled={!escolhendo || processando}
                        onClick={() => alternar(b.id)}
                        className={cn(
                          "flex w-full flex-wrap items-center gap-3 px-5 py-4 text-left transition-colors disabled:cursor-default",
                          ativa ? "bg-primary-soft/60" : "hover:bg-secondary/60",
                        )}
                      >
                        <span
                          aria-hidden="true"
                          className={cn(
                            "grid size-8 place-items-center rounded-lg border text-xs font-bold transition-colors",
                            ativa
                              ? "border-primary bg-primary text-primary-foreground"
                              : "border-border text-muted-foreground",
                          )}
                        >
                          {ativa ? <CheckCircle2 className="size-4" /> : b.tipoSanguineo}
                        </span>
                        <div className="min-w-0 flex-1">
                          <p className="text-sm font-semibold">
                            {b.codigo} · {b.tipoSanguineo}
                          </p>
                          <p className="mt-0.5 text-xs text-muted-foreground">
                            Validade {formatarData(b.validade)} · {b.volumeMl} mL
                          </p>
                        </div>
                        {escassa ? (
                          <span className="inline-flex items-center gap-1 rounded-full border border-warning/25 bg-warning-soft px-2.5 py-1 text-xs font-semibold text-warning">
                            <AlertTriangle className="size-3" aria-hidden="true" /> O- universal
                          </span>
                        ) : null}
                        <span
                          className={cn(
                            "rounded-full border px-2.5 py-1 text-xs font-semibold",
                            b.diasParaVencer <= 5
                              ? "border-warning/25 bg-warning-soft text-warning"
                              : "border-border text-muted-foreground",
                          )}
                        >
                          {b.diasParaVencer} dias p/ vencer
                        </span>
                      </button>
                    </li>
                  );
                })}
              </ul>
            )}
          </Panel>
        </div>

        <div className="space-y-6">
          <motion.div
            {...fadeUp}
            className="rounded-2xl border border-border bg-card p-5 shadow-card lg:sticky lg:top-24"
          >
            <h2 className="text-base font-semibold">Decisão</h2>

            {pendente ? (
              <div className="mt-4 flex flex-col gap-2">
                <motion.button
                  type="button"
                  whileHover={{ y: -2 }}
                  whileTap={{ scale: 0.96 }}
                  onClick={aceitar}
                  disabled={processando || decisao !== null || !estoqueCobre}
                  className="inline-flex items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground shadow-card disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {processando ? (
                    <Loader2 className="size-4 animate-spin" aria-hidden="true" />
                  ) : (
                    <ClipboardCheck className="size-4" aria-hidden="true" />
                  )}
                  Aceitar solicitação
                </motion.button>
                {!estoqueCobre ? (
                  <p className="flex gap-2 rounded-xl border border-warning/25 bg-warning-soft px-3 py-2 text-xs font-medium text-warning">
                    <AlertTriangle className="mt-0.5 size-3.5 shrink-0" aria-hidden="true" />
                    Estoque compatível insuficiente ({volumeDisponivel} de {sol.volumeMl} mL).
                    Recuse informando o motivo.
                  </p>
                ) : null}
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.96 }}
                  onClick={() => setDecisao(decisao === "recusada" ? null : "recusada")}
                  disabled={processando}
                  className="inline-flex items-center justify-center gap-2 rounded-xl border border-border px-4 py-2.5 text-sm font-semibold text-muted-foreground transition-colors hover:border-primary/40 hover:text-primary disabled:cursor-not-allowed disabled:opacity-50"
                >
                  <XCircle className="size-4" aria-hidden="true" /> Recusar solicitação
                </motion.button>
              </div>
            ) : null}

            {escolhendo ? (
              <>
                <p className="mt-1 text-xs text-muted-foreground">
                  {selecionadas.length} de {sol.quantidade} bolsas selecionadas
                </p>
                <div
                  className="mt-3 h-1.5 overflow-hidden rounded-full bg-secondary"
                  role="progressbar"
                  aria-valuenow={selecionadas.length}
                  aria-valuemin={0}
                  aria-valuemax={sol.quantidade}
                  aria-label="Bolsas selecionadas"
                >
                  <motion.div
                    animate={{
                      width: `${Math.min(100, (selecionadas.length / sol.quantidade) * 100)}%`,
                    }}
                    transition={{ type: "spring", stiffness: 220, damping: 26 }}
                    className={cn("h-full rounded-full", completa ? "bg-success" : "bg-primary")}
                  />
                </div>

                {resumoTipos.length > 0 ? (
                  <div className="mt-3 flex flex-wrap gap-1.5">
                    {resumoTipos.map(([tipo, qtd]) => (
                      <span
                        key={tipo}
                        className="rounded-full border border-border px-2 py-0.5 text-xs font-semibold"
                      >
                        {qtd}× {tipo}
                      </span>
                    ))}
                  </div>
                ) : null}

                {escassasUsadas.length > 0 ? (
                  <p className="mt-3 flex gap-2 rounded-xl border border-warning/25 bg-warning-soft px-3 py-2 text-xs font-medium text-warning">
                    <AlertTriangle className="mt-0.5 size-3.5 shrink-0" aria-hidden="true" />
                    {escassasUsadas.length} bolsa(s) O- para receptor {sol.tipoSanguineo}. O- é o
                    estoque mais escasso — use só se não houver alternativa.
                  </p>
                ) : null}

                <motion.button
                  type="button"
                  {...(completa ? { whileHover: { y: -2 }, whileTap: { scale: 0.96 } } : {})}
                  onClick={reservar}
                  disabled={!completa || processando}
                  className="mt-5 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground shadow-card disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {processando ? (
                    <Loader2 className="size-4 animate-spin" aria-hidden="true" />
                  ) : (
                    <PackageCheck className="size-4" aria-hidden="true" />
                  )}
                  Reservar bolsas
                </motion.button>
                {!completa ? (
                  <p className="mt-2 text-center text-xs text-muted-foreground">
                    {faltam > 0
                      ? `Selecione mais ${faltam} bolsa(s) compatível(is) para reservar.`
                      : "Ajuste a seleção para a quantidade pedida."}
                  </p>
                ) : null}
              </>
            ) : null}

            {separada ? (
              <div className="mt-4 space-y-2">
                <p className="rounded-xl border border-success/20 bg-success-soft px-3 py-2.5 text-xs font-medium text-success">
                  Bolsas reservadas. A remessa está em separação.
                </p>
                <button
                  type="button"
                  onClick={() =>
                    void navigate({
                      to: "/hemocentro/distribuicoes/planejar",
                      search: { sol: sol.id },
                    })
                  }
                  className="flex w-full items-center justify-center gap-2 rounded-xl border border-primary/30 bg-primary-soft px-4 py-2.5 text-sm font-semibold text-primary"
                >
                  <Truck className="size-4" aria-hidden="true" /> Planejar distribuição
                </button>
              </div>
            ) : null}

            {!pendente && !escolhendo && !separada ? (
              <p className="mt-4 rounded-xl border border-border bg-secondary px-3 py-2.5 text-xs font-medium text-muted-foreground">
                Esta solicitação já está com status “{sol.status}”. Não há decisão pendente.
              </p>
            ) : null}

            <AnimatePresence>
              {decisao === "recusada" ? (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: "auto" }}
                  exit={{ opacity: 0, height: 0 }}
                  className="mt-4 overflow-hidden"
                >
                  <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                    Motivo da recusa
                  </p>
                  <GrupoOpcoes
                    legenda="Motivo da recusa"
                    variante="cartao"
                    className="mt-2 flex flex-col"
                    itemClassName="text-xs"
                    opcoes={motivosRecusa.map((m) => ({ valor: m, rotulo: m }))}
                    valor={motivo}
                    aoMudar={setMotivo}
                  />
                  <button
                    type="button"
                    onClick={recusar}
                    disabled={processando || !motivo}
                    className="mt-3 w-full rounded-xl border border-destructive/30 bg-destructive/10 px-4 py-2 text-xs font-semibold text-destructive disabled:opacity-50"
                  >
                    Confirmar recusa
                  </button>
                </motion.div>
              ) : null}
            </AnimatePresence>
          </motion.div>

          <Panel title="Condições de armazenamento">
            <ul className="space-y-3 p-5 text-sm">
              <li className="flex items-center gap-2 text-muted-foreground">
                <Thermometer className="size-4 text-primary" aria-hidden="true" />
                {limite
                  ? `Faixa em transporte: ${limite.min} °C a ${limite.max} °C`
                  : "Faixa de transporte não definida"}
              </li>
              <li className="flex items-center gap-2 text-muted-foreground">
                <Droplet className="size-4 text-primary" aria-hidden="true" /> Testes sorológicos
                concluídos
              </li>
              <li className="flex items-center gap-2 text-muted-foreground">
                <Building2 className="size-4 text-primary" aria-hidden="true" /> Destino:{" "}
                {sol.hospital}
              </li>
            </ul>
          </Panel>
        </div>
      </div>
    </AppShell>
  );
}
