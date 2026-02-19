export interface Env {
  PROJECT_ID: string;
  FIREBASE_CLIENT_EMAIL: string;
  FIREBASE_PRIVATE_KEY: string;
  WORKER_SECRET: string;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (request.method !== "POST") {
      return new Response("Method not allowed", { status: 405 });
    }

    const auth = request.headers.get("x-belora-key");
    if (!auth || auth !== env.WORKER_SECRET) {
      return new Response("Unauthorized", { status: 401 });
    }

    let payload: any;
    try {
      payload = await request.json();
    } catch {
      return new Response("Invalid JSON", { status: 400 });
    }

    const targetUserId = String(payload.targetUserId || "").trim();
    const title = String(payload.title || "").trim();
    const body = String(payload.body || "").trim();
    const data = payload.data || {};

    if (!targetUserId || !title || !body) {
      return new Response("Missing fields", { status: 400 });
    }

    try {
      const accessToken = await getAccessToken(env);
      const tokens = await fetchUserTokens(env, accessToken, targetUserId);
      if (!tokens.length) {
        return jsonResponse({ ok: true, sent: 0 });
      }

      const results = await Promise.all(
        tokens.map((token) =>
          sendFcmMessage(env, accessToken, token, {
            title,
            body,
            data,
          })
        )
      );

      const sent = results.filter((r) => r.ok).length;
      return jsonResponse({ ok: true, sent });
    } catch (e: any) {
      return jsonResponse({ ok: false, error: String(e?.message || e) }, 500);
    }
  },
};

function jsonResponse(data: any, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "content-type": "application/json" },
  });
}

async function getAccessToken(env: Env): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = {
    alg: "RS256",
    typ: "JWT",
  };
  const payload = {
    iss: env.FIREBASE_CLIENT_EMAIL,
    scope: "https://www.googleapis.com/auth/firebase.messaging https://www.googleapis.com/auth/datastore",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  };

  const encodedHeader = base64Url(JSON.stringify(header));
  const encodedPayload = base64Url(JSON.stringify(payload));
  const unsignedToken = `${encodedHeader}.${encodedPayload}`;
  const signature = await signJwt(unsignedToken, env.FIREBASE_PRIVATE_KEY);
  const jwt = `${unsignedToken}.${signature}`;

  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: jwt,
    }),
  });

  if (!response.ok) {
    const text = await response.text();
    throw new Error(`Token error: ${text}`);
  }

  const json: any = await response.json();
  return json.access_token;
}

async function fetchUserTokens(env: Env, accessToken: string, userId: string): Promise<string[]> {
  const url = `https://firestore.googleapis.com/v1/projects/${env.PROJECT_ID}/databases/(default)/documents/users/${userId}/fcmTokens`;
  const response = await fetch(url, {
    headers: {
      authorization: `Bearer ${accessToken}`,
    },
  });

  if (!response.ok) {
    return [];
  }

  const json: any = await response.json();
  const docs = json.documents || [];
  const tokens: string[] = [];
  for (const doc of docs) {
    const fields = doc.fields || {};
    const token = fields.token?.stringValue || "";
    if (token) tokens.push(token);
  }
  return tokens;
}

async function sendFcmMessage(
  env: Env,
  accessToken: string,
  token: string,
  payload: { title: string; body: string; data: Record<string, any> }
): Promise<{ ok: boolean }> {
  const url = `https://fcm.googleapis.com/v1/projects/${env.PROJECT_ID}/messages:send`;
  const data: Record<string, string> = {
    title: payload.title,
    body: payload.body,
  };
  for (const [key, value] of Object.entries(payload.data || {})) {
    data[key] = String(value);
  }

  const response = await fetch(url, {
    method: "POST",
    headers: {
      authorization: `Bearer ${accessToken}`,
      "content-type": "application/json",
    },
    body: JSON.stringify({
      message: {
        token,
        data,
      },
    }),
  });

  return { ok: response.ok };
}

function base64Url(input: string): string {
  return btoa(input).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function signJwt(data: string, privateKey: string): Promise<string> {
  const key = await importPrivateKey(privateKey);
  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    key,
    new TextEncoder().encode(data)
  );
  return bufferToBase64Url(signature);
}

async function importPrivateKey(pem: string): Promise<CryptoKey> {
  const pemContents = pem
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
    .replace(/\n/g, "");
  const binaryDerString = atob(pemContents);
  const binaryDer = new Uint8Array(binaryDerString.length);
  for (let i = 0; i < binaryDerString.length; i++) {
    binaryDer[i] = binaryDerString.charCodeAt(i);
  }
  return crypto.subtle.importKey(
    "pkcs8",
    binaryDer.buffer,
    {
      name: "RSASSA-PKCS1-v1_5",
      hash: "SHA-256",
    },
    false,
    ["sign"]
  );
}

function bufferToBase64Url(buffer: ArrayBuffer): string {
  const bytes = new Uint8Array(buffer);
  let binary = "";
  bytes.forEach((b) => (binary += String.fromCharCode(b)));
  return base64Url(binary);
}
