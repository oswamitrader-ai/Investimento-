import { formatBrl, formatBrlCompact, formatBrlWhole } from "./store.js";

const MAX_SIM_MONTHS = 180;
const MONTH_NAMES = ["Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"];

export function monthlyRateFromAnnual(annualPercent) {
  if (annualPercent <= 0) return 0;
  return Math.pow(1 + annualPercent / 100, 1 / 12) - 1;
}

export function formatFutureDate(monthsFromNow) {
  const d = new Date();
  d.setMonth(d.getMonth() + Math.max(0, monthsFromNow));
  return `${MONTH_NAMES[d.getMonth()]}/${String(d.getFullYear()).slice(-2)}`;
}

function projectBalance(startCents, monthlyCents, annualYieldPercent, months, bonusCents = 0) {
  const r = monthlyRateFromAnnual(annualYieldPercent);
  let bal = startCents;
  const baseMonth = new Date().getMonth();
  for (let m = 1; m <= months; m++) {
    const moy = (baseMonth + m) % 12;
    bal = bal * (1 + r) + monthlyCents + (moy === 11 ? bonusCents : 0);
  }
  return Math.round(bal);
}

export function runScenario({
  id,
  title,
  subtitle,
  color,
  currentBalanceCents,
  phaseOneTargetCents,
  totalTargetCents,
  params
}) {
  const monthlyRate = monthlyRateFromAnnual(params.annualYieldPercent);
  const startBalance = Math.max(0, currentBalanceCents + (params.oneTimeBoostCents || 0));
  let balance = startBalance;
  let principal = startBalance;
  let currentMonthly = Math.max(0, params.monthlyContributionCents || 0);

  const points = [{
    monthIndex: 0,
    label: "Hoje",
    balanceCents: startBalance,
    principalCents: startBalance,
    interestCents: 0
  }];

  let monthsToPhaseOne = startBalance >= phaseOneTargetCents ? 0 : null;
  let monthsToGoal = startBalance >= totalTargetCents ? 0 : null;
  let depositedAtGoal = startBalance;
  let interestAtGoal = 0;

  const baseMonth = new Date().getMonth();
  const maxHorizon = 60;

  for (let month = 1; month <= MAX_SIM_MONTHS; month++) {
    const monthOfYear = (baseMonth + month) % 12;
    if (month > 1 && month % 12 === 1 && params.annualStepUpPercent > 0) {
      currentMonthly *= 1 + params.annualStepUpPercent / 100;
    }

    const posInYear = (month - 1) % 12;
    const skipped =
      params.skippedMonthsPerYear === 1 ? posInYear === 6 :
      params.skippedMonthsPerYear === 2 ? (posInYear === 3 || posInYear === 9) :
      params.skippedMonthsPerYear >= 3 ? posInYear % 4 === 2 :
      false;

    const bonus = monthOfYear === 11 ? (params.annualBonusCents || 0) : 0;
    const contrib = (skipped ? 0 : currentMonthly) + bonus;

    balance = balance * (1 + monthlyRate) + contrib;
    principal += contrib;

    const balLong = Math.round(balance);
    const prinLong = Math.round(principal);
    const intLong = Math.max(0, balLong - prinLong);

    if (monthsToPhaseOne === null && balLong >= phaseOneTargetCents) {
      monthsToPhaseOne = month;
    }
    if (monthsToGoal === null && balLong >= totalTargetCents) {
      monthsToGoal = month;
      depositedAtGoal = prinLong;
      interestAtGoal = intLong;
    }

    if (month <= maxHorizon && (monthsToGoal === null || month <= monthsToGoal + 12)) {
      points.push({
        monthIndex: month,
        label: formatFutureDate(month),
        balanceCents: balLong,
        principalCents: prinLong,
        interestCents: intLong
      });
    }

    if (monthsToGoal !== null && month >= monthsToGoal + 12 && month >= 12) break;
  }

  const postGoal12mBalanceCents = monthsToGoal !== null
    ? (points.find((p) => p.monthIndex === monthsToGoal + 12)?.balanceCents ??
        projectBalance(totalTargetCents, params.monthlyContributionCents, params.annualYieldPercent, 12, params.annualBonusCents))
    : points[points.length - 1]?.balanceCents ?? startBalance;

  const estimatedMonthlyPassiveCents = Math.round(totalTargetCents * monthlyRate);

  return {
    id,
    title,
    subtitle,
    color,
    monthlyStartCents: params.monthlyContributionCents,
    annualYieldPercent: params.annualYieldPercent,
    monthsToGoal,
    completionDateLabel: monthsToGoal === 0 ? "Atingida!" : monthsToGoal !== null ? formatFutureDate(monthsToGoal) : "15+ anos",
    monthsToPhaseOne,
    phaseOneDateLabel: monthsToPhaseOne === 0 ? "Concluída" : monthsToPhaseOne !== null ? formatFutureDate(monthsToPhaseOne) : "15+ anos",
    totalDepositedAtGoalCents: depositedAtGoal,
    interestEarnedAtGoalCents: interestAtGoal,
    postGoal12mBalanceCents,
    estimatedMonthlyPassiveCents,
    points
  };
}

function requiredMonthlyForGoal(currentBalanceCents, targetCents, annualYieldPercent, months) {
  if (currentBalanceCents >= targetCents) return 0;
  const r = monthlyRateFromAnnual(annualYieldPercent);
  if (r <= 0.00001) {
    return Math.ceil((targetCents - currentBalanceCents) / Math.max(1, months));
  }
  const factor = Math.pow(1 + r, months);
  const futureCurrent = currentBalanceCents * factor;
  if (futureCurrent >= targetCents) return 0;
  const pmt = ((targetCents - futureCurrent) * r) / (factor - 1);
  return Math.max(0, Math.round(pmt));
}

export function buildSimulationSuite(metrics, params) {
  const cur = metrics.totalInvestedCents;
  const p1 = metrics.phaseOneTargetCents;
  const total = metrics.totalTargetCents;

  const customScenario = runScenario({
    id: "custom",
    title: "Seu Cenário",
    subtitle: `${formatBrlWhole(params.monthlyContributionCents)}/mês • ${params.annualYieldPercent.toFixed(1).replace(".", ",")}% a.a.`,
    color: "#34D399",
    currentBalanceCents: cur,
    phaseOneTargetCents: p1,
    totalTargetCents: total,
    params
  });

  const zeroYieldScenario = runScenario({
    id: "zero",
    title: "Sem Rendimento",
    subtitle: "Dinheiro parado (0% a.a.)",
    color: "#64748B",
    currentBalanceCents: cur,
    phaseOneTargetCents: p1,
    totalTargetCents: total,
    params: { ...params, annualYieldPercent: 0 }
  });

  const boostScenario = runScenario({
    id: "boost150",
    title: "Turbo +R$ 150",
    subtitle: `${formatBrlWhole(params.monthlyContributionCents + 15000)}/mês`,
    color: "#FBBF24",
    currentBalanceCents: cur,
    phaseOneTargetCents: p1,
    totalTargetCents: total,
    params: { ...params, monthlyContributionCents: params.monthlyContributionCents + 15000 }
  });

  const yieldScenario = runScenario({
    id: "yield3",
    title: "Carteira +3% a.a.",
    subtitle: `${(params.annualYieldPercent + 3).toFixed(1).replace(".", ",")}% a.a.`,
    color: "#38BDF8",
    currentBalanceCents: cur,
    phaseOneTargetCents: p1,
    totalTargetCents: total,
    params: { ...params, annualYieldPercent: Math.min(25, params.annualYieldPercent + 3) }
  });

  const bonusScenario = runScenario({
    id: "bonus13",
    title: "Com 13º / Bônus",
    subtitle: "+1 investimento extra de R$ 1.000 em dez",
    color: "#A78BFA",
    currentBalanceCents: cur,
    phaseOneTargetCents: p1,
    totalTargetCents: total,
    params: { ...params, annualBonusCents: Math.max(params.annualBonusCents, 100000) }
  });

  const pauseScenario = runScenario({
    id: "pause2",
    title: "Pausa 2 meses/ano",
    subtitle: "Impacto de ficar sem investir",
    color: "#FB7185",
    currentBalanceCents: cur,
    phaseOneTargetCents: p1,
    totalTargetCents: total,
    params: { ...params, skippedMonthsPerYear: 2 }
  });

  const allScenarios = [
    customScenario,
    boostScenario,
    yieldScenario,
    bonusScenario,
    zeroYieldScenario,
    pauseScenario
  ];

  // Reverse targets
  const reverseTargets = [6, 12, 18, 24, 36].map((months) => {
    const req = requiredMonthlyForGoal(cur, total, params.annualYieldPercent, months);
    return {
      months,
      dateLabel: formatFutureDate(months),
      requiredMonthlyCents: req,
      dailyCents: Math.round(req / 30),
      alreadyReached: cur >= total
    };
  });

  // Sensitivity Matrix
  const matrixAmountsCents = [25000, 45000, 70000, 100000, 150000];
  const matrixYields = [0, 8, 11, 14];
  const matrixCells = matrixAmountsCents.map((amt) =>
    matrixYields.map((yld) => {
      const sc = runScenario({
        id: `m_${amt}_${yld}`,
        title: "",
        subtitle: "",
        color: "",
        currentBalanceCents: cur,
        phaseOneTargetCents: p1,
        totalTargetCents: total,
        params: {
          monthlyContributionCents: amt,
          annualYieldPercent: yld,
          annualBonusCents: 0,
          oneTimeBoostCents: 0,
          annualStepUpPercent: 0,
          skippedMonthsPerYear: 0
        }
      });
      return {
        monthlyCents: amt,
        annualYieldPercent: yld,
        monthsToGoal: sc.monthsToGoal,
        dateLabel: sc.completionDateLabel
      };
    })
  );

  // Milestones from dynamic phases
  let runningTarget = 0;
  const milestoneDefs = [];
  if (total >= 250000) milestoneDefs.push({ title: "Primeiro milhar", targetCents: 100000 });
  metrics.phases.forEach((ph, idx) => {
    runningTarget += ph.targetCents;
    milestoneDefs.push({
      title: `F${idx + 1}: ${ph.title}`,
      targetCents: runningTarget,
      highlight: idx === metrics.phases.length - 1
    });
  });

  const milestones = milestoneDefs.map((def) => {
    if (cur >= def.targetCents) {
      return { ...def, reachedNow: true, monthsAway: 0, dateLabel: "Conquistado" };
    }
    const pt = customScenario.points.find((p) => p.balanceCents >= def.targetCents);
    if (pt) {
      return { ...def, reachedNow: false, monthsAway: pt.monthIndex, dateLabel: pt.label };
    }
    const sc = runScenario({
      id: "ms",
      title: "",
      subtitle: "",
      color: "",
      currentBalanceCents: cur,
      phaseOneTargetCents: p1,
      totalTargetCents: def.targetCents,
      params
    });
    return { ...def, reachedNow: false, monthsAway: sc.monthsToGoal, dateLabel: sc.completionDateLabel };
  });

  const monthsSavedByInterest =
    customScenario.monthsToGoal !== null && zeroYieldScenario.monthsToGoal !== null
      ? Math.max(0, zeroYieldScenario.monthsToGoal - customScenario.monthsToGoal)
      : 0;

  const skippedImpactMonths =
    pauseScenario.monthsToGoal !== null && customScenario.monthsToGoal !== null
      ? Math.max(0, pauseScenario.monthsToGoal - customScenario.monthsToGoal)
      : 0;

  return {
    customScenario,
    zeroYieldScenario,
    boostScenario,
    yieldScenario,
    bonusScenario,
    pauseScenario,
    allScenarios,
    reverseTargets,
    matrixAmountsCents,
    matrixYields,
    matrixCells,
    milestones,
    monthsSavedByInterest,
    skippedImpactMonths,
    dailyEffortCents: Math.round(params.monthlyContributionCents / 30)
  };
}

export function generateLocalTip(metrics, suite, topic) {
  const remaining = Math.max(0, metrics.totalTargetCents - metrics.totalInvestedCents);
  const progressPct = Math.round(metrics.overallProgress * 100);
  const weeklyCents = Math.round((metrics.profile.monthlyGoalCents * 12) / 52);
  const dailyCents = Math.round(metrics.profile.monthlyGoalCents / 30);

  if (topic === "Acelerar Meta") {
    return {
      title: `Como antecipar sua meta para ${suite.boostScenario.completionDateLabel}`,
      summary: `Hoje você já completou ${progressPct}% (${formatBrl(metrics.totalInvestedCents)}). Subir seu investimento mensal em R$ 150 antecipa sua chegada de ${suite.customScenario.completionDateLabel} para ${suite.boostScenario.completionDateLabel} — e usar o 13º salário pode encurtar ainda mais.`,
      actionStep: `Divida seu investimento mensal de ${formatBrl(metrics.profile.monthlyGoalCents)} em ${formatBrl(weeklyCents)} por semana para manter leveza no orçamento.`,
      focusTopic: topic,
      estimatedImpact: suite.monthsSavedByInterest > 0 ? `Juros economizam ${suite.monthsSavedByInterest} meses` : "Aceleração direta"
    };
  }
  if (topic === "Renda Fixa & Liquidez") {
    return {
      title: "Base sólida antes de acelerar risco",
      summary: `Para o perfil ${metrics.profile.investorProfile.toLowerCase()}, manter sua reserva em Tesouro Selic, CDB liquidez diária ou LCI/LCA garante previsibilidade enquanto faltam ${formatBrlCompact(remaining)} para o objetivo total.`,
      actionStep: "Automatize o depósito no dia do pagamento antes dos gastos variáveis.",
      focusTopic: topic,
      estimatedImpact: `~${formatBrl(suite.customScenario.estimatedMonthlyPassiveCents)}/mês de renda passiva na meta`
    };
  }
  if (topic === "Constância") {
    return {
      title: "Proteja sua sequência de investimentos",
      summary: `Ficar 2 meses sem investir no ano atrasa sua chegada em aproximadamente ${suite.skippedImpactMonths} ${suite.skippedImpactMonths === 1 ? "mês" : "meses"} (indo para ${suite.pauseScenario.completionDateLabel}). Mesmo depósitos pequenos no calendário 1 a 141 mantêm o hábito vivo.`,
      actionStep: `Nos meses apertados, separe ao menos ${formatBrl(dailyCents)} por dia para não zerar o mês.`,
      focusTopic: topic,
      estimatedImpact: `Evita atraso de ${suite.skippedImpactMonths} meses`
    };
  }
  return {
    title: "Diagnóstico inteligente do seu plano",
    summary: `Você está com ${formatBrl(metrics.totalInvestedCents)} acumulados de ${formatBrl(metrics.totalTargetCents)} (${progressPct}%). Mantendo ${formatBrl(metrics.profile.monthlyGoalCents)}/mês a ${suite.customScenario.annualYieldPercent.toFixed(1).replace(".", ",")}% a.a., a previsão é concluir em ${suite.customScenario.completionDateLabel}.`,
    actionStep: `Use o modo Mensal Flexível no Painel para acompanhar se há saldo pendente neste mês (${formatBrl(Math.max(0, metrics.profile.monthlyGoalCents - metrics.currentMonthCents))}).`,
    focusTopic: topic || "Estratégia",
    estimatedImpact: `Rendimento acumulado na meta: ${formatBrl(suite.customScenario.interestEarnedAtGoalCents)}`
  };
}

export function answerStrategistQuestion(question, metrics, suite) {
  const q = String(question || "").toLowerCase();
  const remaining = Math.max(0, metrics.totalTargetCents - metrics.totalInvestedCents);
  const progressPct = Math.round(metrics.overallProgress * 100);
  const r12 = suite.reverseTargets.find((r) => r.months === 12);
  const r24 = suite.reverseTargets.find((r) => r.months === 24);

  if (q.includes("quando") || q.includes("data") || q.includes("tempo") || q.includes("prazo")) {
    return `No seu cenário atual (${formatBrlWhole(suite.customScenario.monthlyStartCents)}/mês a ${suite.customScenario.annualYieldPercent.toFixed(1).replace(".", ",")}% a.a.), você atinge a meta total em ${suite.customScenario.completionDateLabel}.\n\n• Com +R$ 150/mês: ${suite.boostScenario.completionDateLabel}\n• Com 13º/bônus de R$ 1.000: ${suite.bonusScenario.completionDateLabel}\n• Sem rendimento (0%): ${suite.zeroYieldScenario.completionDateLabel}`;
  }
  if (q.includes("quanto") && (q.includes("12") || q.includes("ano") || q.includes("mês") || q.includes("mes"))) {
    return `Para bater ${formatBrl(metrics.totalTargetCents)} saindo de ${formatBrl(metrics.totalInvestedCents)}:\n\n• Em 12 meses (${r12?.dateLabel}): ${formatBrl(r12?.requiredMonthlyCents || 0)}/mês (${formatBrl(r12?.dailyCents || 0)}/dia)\n• Em 24 meses (${r24?.dateLabel}): ${formatBrl(r24?.requiredMonthlyCents || 0)}/mês (${formatBrl(r24?.dailyCents || 0)}/dia)`;
  }
  if (q.includes("pausa") || q.includes("pular") || q.includes("atras")) {
    return `Se você pular 2 meses por ano, sua data estimada salta de ${suite.customScenario.completionDateLabel} para ${suite.pauseScenario.completionDateLabel} (cerca de ${suite.skippedImpactMonths} meses de atraso).\n\nDica: mesmo em meses difíceis, marque um número pequeno no calendário 1 a 141 para manter o ritmo.`;
  }
  if (q.includes("juro") || q.includes("rend") || q.includes("passiv")) {
    return `Com ${suite.customScenario.annualYieldPercent.toFixed(1).replace(".", ",")}% a.a., os juros compostos geram cerca de ${formatBrl(suite.customScenario.interestEarnedAtGoalCents)} até você bater a meta e economizam ${suite.monthsSavedByInterest} meses frente ao dinheiro parado.\n\nDepois de atingir ${formatBrl(metrics.totalTargetCents)}, a renda passiva estimada é de ${formatBrl(suite.customScenario.estimatedMonthlyPassiveCents)}/mês.`;
  }
  if (q.includes("divid") || q.includes("seman") || q.includes("diár") || q.includes("diar")) {
    const weekly = Math.round((metrics.profile.monthlyGoalCents * 12) / 52);
    const daily = Math.round(metrics.profile.monthlyGoalCents / 30);
    return `Com base na sua meta mensal de ${formatBrl(metrics.profile.monthlyGoalCents)}:\n\n• Meta semanal (~4,3 sem/mês): ${formatBrl(weekly)}\n• Meta diária (30 dias/mês): ${formatBrl(daily)}\n\nQuebrar em metas menores reduz a resistência para investir!`;
  }
  return `Resumo do seu momento (${progressPct}% concluído):\n\n• Acumulado: ${formatBrl(metrics.totalInvestedCents)} de ${formatBrl(metrics.totalTargetCents)}\n• Falta: ${formatBrl(remaining)}\n• Previsão atual: ${suite.customScenario.completionDateLabel}\n• Melhor atalho testado: Turbo +R$ 150 → ${suite.boostScenario.completionDateLabel}\n\nPergunte sobre: prazo, quanto investir em 12 meses, impacto de pular meses, juros compostos ou metas semanal/diária.`;
}
