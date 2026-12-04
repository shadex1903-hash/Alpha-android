const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { AccessToken } = require("livekit-server-sdk");

initializeApp();

const livekitApiKey = defineSecret("LIVEKIT_API_KEY");
const livekitApiSecret = defineSecret("LIVEKIT_API_SECRET");
const livekitUrl = defineSecret("LIVEKIT_URL");

exports.createVoiceToken = onCall(
  { secrets: [livekitApiKey, livekitApiSecret, livekitUrl], region: "europe-west1" },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Ses odasına katılmak için giriş yapmalısın.");
    }

    const roomId = request.data && request.data.roomId;
    if (typeof roomId !== "string" || !/^[A-Za-z0-9_-]{1,128}$/.test(roomId)) {
      throw new HttpsError("invalid-argument", "Geçersiz oda kimliği.");
    }

    const db = getFirestore();
    const roomSnapshot = await db.collection("rooms").doc(roomId).get();
    if (!roomSnapshot.exists) {
      throw new HttpsError("not-found", "Oda bulunamadı.");
    }

    const room = roomSnapshot.data();
    const members = Array.isArray(room.memberIds) ? room.memberIds : [];
    if (room.isActive !== true || !members.includes(request.auth.uid)) {
      throw new HttpsError("permission-denied", "Önce aktif odaya katılmalısın.");
    }

    const token = new AccessToken(livekitApiKey.value(), livekitApiSecret.value(), {
      identity: request.auth.uid,
      ttl: "15m",
    });
    token.addGrant({
      roomJoin: true,
      room: `alpha_${roomId}`,
      canPublish: true,
      canSubscribe: true,
    });

    return { url: livekitUrl.value(), token: await token.toJwt() };
  }
);
