const crypto = require("crypto");

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function isValidHttpsUrl(raw) {
  try {
    const u = new URL(raw);
    return u.protocol === "https:" && Boolean(u.hostname);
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
  const payerName = String(body.payerName || "").trim().slice(0, 40);
  const description = String(body.description || "Investimento Meta 10K").trim().slice(0, 80);
  const externalRef = String(body.externalReference || `meta10k_${Date.now()}`).trim().slice(0, 64);

  if (!Number.isInteger(amountCents) || amountCents < 100 || amountCents > 1_000_000_000) {
    return res.status(400).json({ error: "Valor inválido (mínimo R$ 1,00)." });
  }
  if (!EMAIL_RE.test(payerEmail)) {
    return res.status(400).json({ error: "E-mail do pagador inválido." });
  }

  try {
    const mpResponse = await fetch("https://api.mercadopago.com/v1/payments", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${accessToken}`,
        "X-Idempotency-Key": crypto.randomUUID()
      },
      body: JSON.stringify({
        transaction_amount: amountCents / 100,
        description,
        payment_method_id: "pix",
        external_reference: externalRef,
        payer: {
          email: payerEmail,
          ...(payerName ? { first_name: payerName } : {})
        }
      })
    });

    const data = await mpResponse.json().catch(() => ({}));
    if (!mpResponse.ok) {
      return res.status(mpResponse.status).json({
        error: data.message || "Erro ao criar cobrança Pix no Mercado Pago."
      });
    }

    const tx = data.point_of_interaction?.transaction_data || {};
    const safeTicketUrl = isValidHttpsUrl(tx.ticket_url || "") ? tx.ticket_url : "";

    return res.status(200).json({
      paymentId: String(data.id || ""),
      status: String(data.status || "pending"),
      statusDetail: String(data.status_detail || ""),
      qrCode: String(tx.qr_code || ""),
      qrCodeBase64: String(tx.qr_code_base64 || ""),
      ticketUrl: safeTicketUrl,
      expiresAt: String(data.date_of_expiration || "")
    });
  } catch {
    return res.status(502).json({ error: "Falha ao conectar com a API do Mercado Pago." });
  }
};
