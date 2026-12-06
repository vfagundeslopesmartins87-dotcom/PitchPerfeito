const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPitchPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Mentoria Destrava Conteúdo",
    audience: "Criadores",
    format: "Reels 45s",
    durationLabel: "45s",
    durationSeconds: 45,
    tone: "Direto e prático",
    problemAnswer: "Ajudo criadores a transformar conhecimento em vídeos curtos que vendem.",
    offerAnswer: "Mentoria com estrutura de 3 blocos em 15 minutos por dia.",
    hookText: "Se você grava vídeos todo dia e ainda depende de indicação, o problema não é o algoritmo.",
    bodyText: "A maioria dos criadores explica o produto inteiro antes de mostrar o resultado.",
    ctaText: "Comenta PITCH aqui embaixo que eu te envio o guia gratuito.",
    extraHooks: [
      "Contraste • Pare de postar dicas soltas.",
      "Prova rápida • Um roteiro de 45s gerou 18 conversas."
    ],
    whatsappMessage: "Oi! Montei uma estrutura curta de 15 min/dia para transformar visualizações em pedidos.",
    favorite: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPrefsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    planTier: "free",
    billingCycle: "monthly",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pitches").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("pitches").doc("p1").set(validPitchPayload(ALICE_UID))
  );
});

test("Authenticated owner: valid UserPreferences create and update succeed; invalid or cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validPrefsPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "pro_trial",
      billingCycle: "annual",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject listing /users
  await assertFails(aliceDb.collection("users").get());

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      planTier: "free",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validPrefsPayload(BOB_UID, { isAdmin: true }))
  );
});

test("Authenticated owner: valid Pitch create, list, partial favorite update, regenerate update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const pitchRef = aliceDb.collection("users").doc(ALICE_UID).collection("pitches").doc("pitch_1");

  await assertSucceeds(pitchRef.set(validPitchPayload(ALICE_UID)));

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pitches").get()
  );

  // Favorite toggle update
  await assertSucceeds(
    pitchRef.update({
      favorite: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Full CRUD record update (mirrors PitchRepository.updatePitch)
  await assertSucceeds(
    pitchRef.update({
      title: "Mentoria Destrava v2",
      audience: "Vendedores",
      format: "Pitch 60s",
      durationLabel: "60s",
      durationSeconds: 60,
      tone: "Provocador",
      problemAnswer: "Vendedores B2B que perdem reuniões nos primeiros segundos.",
      offerAnswer: "Treinamento prático de abertura e fechamento.",
      hookText: "Novo gancho testado.",
      bodyText: "Novo corpo testado.",
      ctaText: "Novo CTA.",
      extraHooks: ["Gancho 1"],
      whatsappMessage: "Nova mensagem.",
      favorite: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(pitchRef.delete());
});

test("Security bounds: reject @DocumentId id field, immutable field edits, cross-user access, invalid audience, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const alicePitches = aliceDb.collection("users").doc(ALICE_UID).collection("pitches");
  await assertSucceeds(alicePitches.doc("pitch_ok").set(validPitchPayload(ALICE_UID)));

  // Reject @DocumentId `id` inside payload
  await assertFails(
    alicePitches.doc("pitch_with_id").set(validPitchPayload(ALICE_UID, { id: "pitch_with_id" }))
  );

  // Reject invalid audience
  await assertFails(
    alicePitches.doc("pitch_bad_aud").set(validPitchPayload(ALICE_UID, { audience: "Invalid" }))
  );

  // Reject future timestamp
  await assertFails(
    alicePitches.doc("pitch_future").set(validPitchPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject immutable createdAt edit
  await assertFails(
    alicePitches.doc("pitch_ok").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pitches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pitches").doc("pitch_ok").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("pitches").doc("pitch_ok").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
