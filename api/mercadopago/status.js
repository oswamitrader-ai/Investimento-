const PAYMENT_ID_RE = /^[0-9]{1,30}$/;

module.exports = async function handler(req, res) {
  if (req.method !== "GET") {
    return res.status(405).json({ error: "Método não permitido." });
  }

  const accessToken = (process.env.MERCADO_PAGO_ACCESS_TOKEN || "").trim();
  if (!accessToken || accessToken.includes("_DEFAULT_VALUE")) {
    return res.status(503).json({
      error: "MERCADO_PAGO_ACCESS_TOKEN não configurado no servidor."
    });
  }

  const paymentId = String(req.query?.paymentId || "").trim();
  if (!PAYMENT_ID_RE.test(paymentId)) {
    return res.status(400).json({ error: "ID de pagamento inválido." });
  }

  try {
    const mpResponse = await fetch(`https://api.mercadopago.com/v1/payments/${encodeURIComponent(paymentId)}`, {
      method: "GET",
      headers: {
        Authorization: `Bearer ${accessToken}`
      }
    });

    const data = await mpResponse.json().catch(() => ({}));
    if (!mpResponse.ok) {
      return res.status(mpResponse.status).json({
        error: data.message || "Não foi possível consultar o pagamento."
      });
    }

    return res.status(200).json({
      paymentId: String(data.id || paymentId),
      status: String(data.status || "pending"),
      statusDetail: String(data.status_detail || "")
    });
  } catch {
    return res.status(502).json({ error: "Falha ao consultar o Mercado Pago." });
  }
};
