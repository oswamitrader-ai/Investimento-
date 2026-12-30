const crypto = require("crypto");

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function isAllowedCheckoutUrl(raw) {
  try {
    const u = new URL(raw);
    const host = u.hostname.toLowerCase();
    return u.protocol === "https:" && (
      host === "mercadopago.com" ||
      host === "mercadopago.com.br" ||
      host.endsWith(".mercadopago.com") ||
      host.endsWith(".mercadopago.com.br")
    );
  } catch {
    return false;
  }
}

function isAllowedBackUrl(raw) {
  if (!raw || typeof raw !== "string") return false;
  const trimmed = raw.trim();
  if (trimmed === "meta10k://checkout/retorno") return true;
  try {
    const u = new URL(trimmed);
    return u.protocol === "https:" && u.hostname.length > 0;
  } catch {
    return false;
  }
}

module.exports = async function handler(req, res) {
  if (req.method !== "POST") {
    return res.status(405).json({ error: "Método não permitido." });
  }

  const accessToken = (process.env.MERCADO_PAGO_ACCESS_TOKEN || "").trim();
  if (!accessToken || accessToken.includes("_DEFAULT_VALUE")) {
    return res.status(503).json({
      error: "MERCADO_PAGO_ACCESS_TOKEN não configurado no servidor."
    });
  }

  const body = typeof req.body === "object" && req.body !== null ? req.body : {};
  const amountCents = Number(body.amountCents);
  const payerEmail = String(body.payerEmail || "").trim();
  const description = String(body.description || "Investimento Meta 10K").trim().slice(0, 80);
  const externalRef = String(body.externalReference || `meta10k_${Date.now()}`).trim().slice(0, 64);
  const rawBackUrl = String(body.backUrl || "").trim();
  const safeBackUrl = isAllowedBackUrl(rawBackUrl) ? rawBackUrl : "";

  if (!Number.isInteger(amountCents) || amountCents < 100 || amountCents > 1_000_000_000) {
    return res.status(400).json({ error: "Valor inválido (mínimo R$ 1,00)." });
  }

  try {
    const payload = {
      items: [
        {
          id: "meta10k_aporte",
          title: description,
          quantity: 1,
          currency_id: "BRL",
          unit_price: amountCents / 100
        }
      ],
      external_reference: externalRef,
      statement_descriptor: "META10K",
      ...(safeBackUrl
        ? {
            back_urls: {
              success: safeBackUrl,
              failure: safeBackUrl,
              pending: safeBackUrl
            },
            auto_return: "approved"
          }
        : {}),
      ...(EMAIL_RE.test(payerEmail) ? { payer: { email: payerEmail } } : {})
    };

    const mpResponse = await fetch("https://api.mercadopago.com/checkout/preferences", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${accessToken}`,
        "X-Idempotency-Key": crypto.randomUUID()
      },
      body: JSON.stringify(payload)
    });

    const data = await mpResponse.json().catch(() => ({}));
    if (!mpResponse.ok) {
      return res.status(mpResponse.status).json({
        error: data.message || "Erro ao criar Checkout Pro no Mercado Pago."
      });
    }

    const initPoint = isAllowedCheckoutUrl(data.init_point || "") ? data.init_point : "";
    const sandboxInitPoint = isAllowedCheckoutUrl(data.sandbox_init_point || "") ? data.sandbox_init_point : "";

    if (!initPoint && !sandboxInitPoint) {
      return res.status(502).json({ error: "Link de checkout inválido retornado pelo Mercado Pago." });
    }

    return res.status(200).json({
      preferenceId: String(data.id || ""),
      initPoint,
      sandboxInitPoint
    });
  } catch {
    return res.status(502).json({ error: "Falha ao conectar com a API do Mercado Pago." });
  }
};
