const { onCall, HttpsError } = require("firebase-functions/v2/https");
const logger = require("firebase-functions/logger");
const admin = require("firebase-admin");

if (!admin.apps.length) {
	admin.initializeApp();
}

const db = admin.firestore();
const ADMIN_EMAILS = new Set([
	"rscreations.tech@gmail.com",
]);

async function assertAdmin(request) {
	if (!request.auth) {
		throw new HttpsError("unauthenticated", "Authentication required.");
	}

	const callerUid = request.auth.uid;
	const tokenEmail = String(request.auth.token?.email || "").trim().toLowerCase();
	const callerDoc = await db.collection("users").doc(callerUid).get();
	const role = String(callerDoc.get("role") || "").trim().toLowerCase();
	const isAdminFlag = callerDoc.get("isAdmin") === true;
	const docEmail = String(callerDoc.get("email") || "").trim().toLowerCase();
	const isAdminEmail = ADMIN_EMAILS.has(tokenEmail) || ADMIN_EMAILS.has(docEmail);

	if (!(role === "admin" || isAdminFlag || isAdminEmail)) {
		throw new HttpsError("permission-denied", "Admin access required.");
	}

	return callerUid;
}

async function deleteQueryDocs(query) {
	while (true) {
		const snapshot = await query.limit(300).get();
		if (snapshot.empty) break;
		const batch = db.batch();
		snapshot.docs.forEach((doc) => batch.delete(doc.ref));
		await batch.commit();
	}
}

async function deleteChatWithMessages(chatRef) {
	await deleteQueryDocs(chatRef.collection("messages"));
	await chatRef.delete();
}

async function sendAdminNotice(adminUid, targetUserId, reason) {
	if (!targetUserId) return;

	const existingChats = await db.collection("chats")
		.where("participants", "array-contains", adminUid)
		.get();

	let chatRef = null;
	for (const doc of existingChats.docs) {
		const participants = doc.get("participants");
		if (Array.isArray(participants) && participants.includes(targetUserId)) {
			chatRef = doc.ref;
			break;
		}
	}

	if (!chatRef) {
		chatRef = await db.collection("chats").add({
			participants: [adminUid, targetUserId],
			createdAt: admin.firestore.FieldValue.serverTimestamp(),
		});
	}

	await chatRef.collection("messages").add({
		senderId: adminUid,
		text: reason || "Your post is deleted for some reason. If this is not please report an issue from your profile page.",
		type: "admin_notice",
		createdAt: admin.firestore.FieldValue.serverTimestamp(),
		readAt: null,
	});
}

exports.adminDeletePost = onCall({ region: "us-central1", timeoutSeconds: 120 }, async (request) => {
	const adminUid = await assertAdmin(request);
	const postId = String(request.data?.postId || "").trim();
	const reason = String(request.data?.reason || "").trim();

	if (!postId) {
		throw new HttpsError("invalid-argument", "postId is required.");
	}

	const postRef = db.collection("posts").doc(postId);
	const postSnap = await postRef.get();
	if (!postSnap.exists) {
		return { ok: true, deleted: false, reason: "Post already deleted." };
	}

	const ownerId = String(postSnap.get("userId") || "").trim();

	await deleteQueryDocs(db.collection("chat_requests").where("postId", "==", postId));

	const chatSnap = await db.collection("chats").where("postId", "==", postId).get();
	for (const chatDoc of chatSnap.docs) {
		await deleteChatWithMessages(chatDoc.ref);
	}

	await postRef.delete();

	if (ownerId && ownerId !== adminUid) {
		await sendAdminNotice(adminUid, ownerId, reason);
	}

	return { ok: true, deleted: true };
});

exports.adminDeleteUserCompletely = onCall({ region: "us-central1", timeoutSeconds: 540, memory: "512MiB" }, async (request) => {
	await assertAdmin(request);
	const targetUid = String(request.data?.uid || "").trim();

	if (!targetUid) {
		throw new HttpsError("invalid-argument", "uid is required.");
	}

	const postSnap = await db.collection("posts").where("userId", "==", targetUid).get();
	const postIds = postSnap.docs.map((doc) => doc.id);

	for (const postId of postIds) {
		await deleteQueryDocs(db.collection("chat_requests").where("postId", "==", postId));
		const relatedChats = await db.collection("chats").where("postId", "==", postId).get();
		for (const chatDoc of relatedChats.docs) {
			await deleteChatWithMessages(chatDoc.ref);
		}
	}

	await deleteQueryDocs(db.collection("chat_requests").where("requesterId", "==", targetUid));
	await deleteQueryDocs(db.collection("chat_requests").where("postOwnerId", "==", targetUid));
	await deleteQueryDocs(db.collection("reports").where("reporterId", "==", targetUid));
	await deleteQueryDocs(db.collection("reports").where("reportedUserId", "==", targetUid));

	const userChats = await db.collection("chats")
		.where("participants", "array-contains", targetUid)
		.get();
	for (const chatDoc of userChats.docs) {
		await deleteChatWithMessages(chatDoc.ref);
	}

	for (const postDoc of postSnap.docs) {
		await postDoc.ref.delete();
	}

	await db.collection("users").doc(targetUid).delete();

	try {
		await admin.auth().deleteUser(targetUid);
	} catch (e) {
		if (e.code !== "auth/user-not-found") {
			logger.error("Failed deleting auth user", { targetUid, error: e.message });
			throw new HttpsError("internal", "Failed to delete Auth user.");
		}
	}

	return { ok: true, deletedUid: targetUid };
});
