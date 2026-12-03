import type { A11yPrefs } from "../a11y/prefs";
import { postForBlob, fetchBlob, request, sendFile } from "./client";
import type {
  Application,
  ApplicationDetail,
  ApplicationEvent,
  ApplicationState,
  AssistReview,
  EnvioAutomatico,
  BatchTransitionResult,
  Contact,
  ContactInput,
  CreatedToken,
  DocumentKind,
  DocumentReading,
  Entry,
  StoredDocument,
  BoardColumn,
  CoverLetter,
  BulkCreateResult,
  BulkUpdateInput,
  CatalogEntry,
  CreateApplicationInput,
  EventSource,
  ImportResult,
  InterviewQuestion,
  Job,
  JobInput,
  JobSummary,
  LinkDraft,
  MatchResult,
  Me,
  NotificationItem,
  NotificationList,
  NotificationPreference,
  NotificationSettings,
  Page,
  PendingItem,
  PersonalToken,
  PreferencesView,
  Profile,
  ProfileInput,
  ProfileSummary,
  Resume,
  SalaryStats,
  SimilarBasis,
  SimilarJob,
  SkillDemand,
  SuggestedAnswer,
  Source,
  SourceInput,
  SourceRun,
  Summary,
  TokenResponse,
  TransitionResult,
  SystemVersion,
} from "./types";
import type { Contest, ContestInput, DocumentosPessoais, TwoFactorChallenge, TwoFactorSetup, TwoFactorStatus } from "./types";

const id = (value: string) => encodeURIComponent(value);

/** Monta a query string só com os filtros preenchidos. */
export function query(params: Record<string, string | number | boolean | null | undefined>): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== null && value !== undefined && value !== "") {
      search.set(key, String(value));
    }
  });
  const text = search.toString();
  return text ? `?${text}` : "";
}

export const api = {
  register: (body: { email: string; password: string; firstName: string; lastName: string; locale: string; timeZone: string; termsVersion?: string }) =>
    request<TokenResponse>("/api/v1/auth/register", {
      method: "POST",
      body,
      anonymous: true,
    }),
  login: (body: { email: string; password: string; rememberMe: boolean }) =>
    request<TokenResponse | TwoFactorChallenge>("/api/v1/auth/login", {
      method: "POST",
      body,
      anonymous: true,
    }),
  twoFactorLogin: (desafio: string, codigo: string) =>
    request<TokenResponse>("/api/v1/auth/2fa", { method: "POST", body: { desafio, codigo }, anonymous: true }),
  emailStatus: () => request<{ ativo: boolean }>("/api/v1/publico/email", { anonymous: true }),
  confirmEmail: (token: string) => request<void>("/api/v1/auth/email/confirmar", { method: "POST", body: { token }, anonymous: true }),
  resendConfirmation: () => request<void>("/api/v1/me/email/reenviar", { method: "POST", body: {} }),
  forgotPassword: (email: string) => request<void>("/api/v1/auth/senha/esqueci", { method: "POST", body: { email }, anonymous: true }),
  resetPassword: (token: string, newPassword: string) =>
    request<void>("/api/v1/auth/senha/redefinir", { method: "POST", body: { token, newPassword }, anonymous: true }),
  twoFactorStatus: () => request<TwoFactorStatus>("/api/v1/me/2fa"),
  twoFactorStart: (senha: string) => request<TwoFactorSetup>("/api/v1/me/2fa/iniciar", { method: "POST", body: { senha } }),
  twoFactorEnable: (codigo: string) => request<{ codigos: string[] }>("/api/v1/me/2fa/ativar", { method: "POST", body: { codigo } }),
  twoFactorDisable: (senha: string, codigo: string) => request<void>("/api/v1/me/2fa/desativar", { method: "POST", body: { senha, codigo } }),
  twoFactorRenewCodes: (senha: string, codigo: string) =>
    request<{ codigos: string[] }>("/api/v1/me/2fa/codigos", { method: "POST", body: { senha, codigo } }),
  logout: () => request<void>("/api/v1/auth/logout", { method: "POST", anonymous: true }),
  me: () => request<Me>("/api/v1/me"),

  summary: () => request<Summary>("/api/v1/dashboard/summary"),
  pending: () => request<PendingItem[]>("/api/v1/dashboard/pending"),

  profiles: () => request<ProfileSummary[]>("/api/v1/profiles"),
  profile: (profileId: string) => request<Profile>(`/api/v1/profiles/${id(profileId)}`),
  createProfile: (body: ProfileInput) => request<Profile>("/api/v1/profiles", { method: "POST", body }),
  updateProfile: (profileId: string, body: ProfileInput) =>
    request<Profile>(`/api/v1/profiles/${id(profileId)}`, {
      method: "PUT",
      body,
    }),
  deleteProfile: (profileId: string) => request<void>(`/api/v1/profiles/${id(profileId)}`, { method: "DELETE" }),

  sourceCatalog: () => request<CatalogEntry[]>("/api/v1/sources/catalog"),
  sources: (profileId?: string) => request<Source[]>(`/api/v1/sources${query({ profileId })}`),
  createSources: (body: { sources: SourceInput[]; profileIds: string[]; frequencyMinutes: number; keywords: string[] }) =>
    request<BulkCreateResult>("/api/v1/sources/bulk", { method: "POST", body }),
  updateSources: (body: BulkUpdateInput) => request<Source[]>("/api/v1/sources/bulk-update", { method: "POST", body }),
  deleteSource: (sourceId: string) => request<void>(`/api/v1/sources/${id(sourceId)}`, { method: "DELETE" }),
  runSource: (sourceId: string) =>
    request<SourceRun>(`/api/v1/sources/${id(sourceId)}/run`, {
      method: "POST",
    }),
  checkSource: (sourceId: string, body: { jobsRegistered: number; note: string | null }) =>
    request<SourceRun>(`/api/v1/sources/${id(sourceId)}/check`, {
      method: "POST",
      body,
    }),
  sourceRuns: (sourceId: string) => request<SourceRun[]>(`/api/v1/sources/${id(sourceId)}/runs`),

  setFavorite: (jobId: string, favorite: boolean) =>
    request<JobSummary>(`/api/v1/jobs/${id(jobId)}/favorite`, {
      method: "PUT",
      body: { favorite },
    }),
  similarJobs: (params: { basis: SimilarBasis; minScore: number; limit?: number }) => request<SimilarJob[]>(`/api/v1/jobs/similar${query(params)}`),
  jobs: (params: { page?: number; size?: number; sourceId?: string; favorite?: boolean }) => request<Page<JobSummary>>(`/api/v1/jobs${query(params)}`),
  job: (jobId: string) => request<Job>(`/api/v1/jobs/${id(jobId)}`),
  createJob: (body: JobInput) => request<Job>("/api/v1/jobs", { method: "POST", body }),
  /** Candidatura em um clique: deixa a vaga "preparada" e devolve o endereço que a extensão vai preencher. */
  candidatar: (jobId: string) =>
    request<{ applicationId: string; url: string; jaEnviada: boolean }>("/api/v1/assist/candidatar", { method: "POST", body: { jobId } }),
  envioAutomatico: () => request<EnvioAutomatico>("/api/v1/assist/envio-automatico/estado", { method: "POST" }),
  definirEnvioAutomatico: (body: { ativo: boolean; avisoAceito: boolean }) =>
    request<EnvioAutomatico>("/api/v1/assist/envio-automatico", { method: "POST", body }),
  assistAnswers: (jobId: string, profileId: string) => request<SuggestedAnswer[]>(`/api/v1/jobs/${id(jobId)}/assist/answers${query({ profileId })}`),
  assistReview: (jobId: string, profileId: string) => request<AssistReview>(`/api/v1/jobs/${id(jobId)}/assist/review${query({ profileId })}`),
  resume: (profileId: string, jobId?: string) => request<Resume>(`/api/v1/profiles/${id(profileId)}/resume${query({ jobId })}`),
  coverLetter: (profileId: string, jobId?: string) => request<CoverLetter>(`/api/v1/profiles/${id(profileId)}/cover-letter${query({ jobId })}`),
  interview: (jobId: string, profileId: string) => request<InterviewQuestion[]>(`/api/v1/jobs/${id(jobId)}/interview${query({ profileId })}`),
  careerSalary: (params: { title?: string }) => request<SalaryStats[]>(`/api/v1/career/salary${query(params)}`),
  careerSkills: (params: { profileId?: string; title?: string }) => request<SkillDemand[]>(`/api/v1/career/skills${query(params)}`),
  profileDocuments: (profileId: string) => request<StoredDocument[]>(`/api/v1/profiles/${id(profileId)}/documents`),
  saveProfileDocument: (profileId: string, kind: DocumentKind, file: File) => {
    const form = new FormData();
    form.append("kind", kind);
    form.append("file", file);
    return sendFile<StoredDocument>(`/api/v1/profiles/${id(profileId)}/documents`, form);
  },
  applicationDocuments: (applicationId: string) => request<StoredDocument[]>(`/api/v1/applications/${id(applicationId)}/documents`),
  saveApplicationDocument: (applicationId: string, file: File) => {
    const form = new FormData();
    form.append("file", file);
    return sendFile<StoredDocument>(`/api/v1/applications/${id(applicationId)}/documents`, form);
  },
  downloadDocument: (documentId: string) => fetchBlob(`/api/v1/documents/${id(documentId)}/download`),
  deleteDocument: (documentId: string) => request<void>(`/api/v1/documents/${id(documentId)}`, { method: "DELETE" }),
  readStoredDocument: (documentId: string) => request<DocumentReading>(`/api/v1/documents/${id(documentId)}/read`),
  readDocument: (file: File) => {
    const form = new FormData();
    form.append("file", file);
    return sendFile<DocumentReading>("/api/v1/documents/read", form);
  },
  readLinkDocument: (url: string) => request<DocumentReading>("/api/v1/documents/read-link", { method: "POST", body: { url } }),
  appendEntry: (profileId: string, entry: Partial<Entry> & { kind: string; title: string }) =>
    request<Profile>(`/api/v1/profiles/${id(profileId)}/entries`, { method: "POST", body: entry }),
  accessibility: () => request<A11yPrefs | null>("/api/v1/me/accessibility"),
  documentos: () => request<DocumentosPessoais | null>("/api/v1/me/documentos"),
  documentosCompletos: () => request<DocumentosPessoais | null>("/api/v1/me/documentos/completo"),
  salvarDocumentos: (docs: DocumentosPessoais) => request<DocumentosPessoais | null>("/api/v1/me/documentos", { method: "PUT", body: docs }),
  apagarDocumentos: () => request<void>("/api/v1/me/documentos", { method: "DELETE" }),
  saveAccessibility: (prefs: A11yPrefs) => request<A11yPrefs>("/api/v1/me/accessibility", { method: "PUT", body: prefs }),
  jobFromLink: (url: string) => request<LinkDraft>("/api/v1/jobs/from-link", { method: "POST", body: { url } }),
  importApplications: (csv: string) => request<ImportResult>("/api/v1/applications/import", { method: "POST", body: { csv } }),
  matches: (jobId: string) => request<MatchResult[]>(`/api/v1/jobs/${id(jobId)}/matches`),

  applications: (params: Record<string, string | number | boolean | undefined>) => request<Page<Application>>(`/api/v1/applications${query(params)}`),
  board: (params: Record<string, string | undefined>) => request<BoardColumn[]>(`/api/v1/applications/board${query(params)}`),
  application: (applicationId: string) => request<ApplicationDetail>(`/api/v1/applications/${id(applicationId)}`),
  createApplication: (body: CreateApplicationInput, idempotencyKey: string) =>
    request<Application>("/api/v1/applications", {
      method: "POST",
      body,
      headers: { "Idempotency-Key": idempotencyKey },
    }),
  transition: (
    applicationId: string,
    body: {
      toState: ApplicationState;
      source: EventSource;
      evidence: string;
      nextAction?: string | null;
    },
  ) => request<TransitionResult>(`/api/v1/applications/${id(applicationId)}/transitions`, { method: "POST", body }),
  batchTransition: (body: { ids: string[]; toState: ApplicationState; evidence: string }) =>
    request<BatchTransitionResult>("/api/v1/applications/batch/transitions", {
      method: "POST",
      body,
    }),
  contacts: (applicationId: string) => request<Contact[]>(`/api/v1/applications/${id(applicationId)}/contacts`),
  addContact: (applicationId: string, body: ContactInput) =>
    request<Contact>(`/api/v1/applications/${id(applicationId)}/contacts`, {
      method: "POST",
      body,
    }),
  deleteContact: (applicationId: string, contactId: string) =>
    request<void>(`/api/v1/applications/${id(applicationId)}/contacts/${id(contactId)}`, { method: "DELETE" }),
  addNote: (applicationId: string, text: string) =>
    request<ApplicationEvent>(`/api/v1/applications/${id(applicationId)}/notes`, { method: "POST", body: { text } }),
  acceptSuggestion: (applicationId: string, eventId: string) =>
    request<TransitionResult>(`/api/v1/applications/${id(applicationId)}/suggestions/${id(eventId)}/accept`, { method: "POST" }),
  dismissSuggestion: (applicationId: string, eventId: string) =>
    request<void>(`/api/v1/applications/${id(applicationId)}/suggestions/${id(eventId)}/dismiss`, { method: "POST" }),
  deleteApplication: (applicationId: string) =>
    request<void>(`/api/v1/applications/${id(applicationId)}`, {
      method: "DELETE",
    }),

  tokens: () => request<PersonalToken[]>("/api/v1/tokens"),
  createToken: (body: { name: string; days?: number; neverExpires?: boolean }) => request<CreatedToken>("/api/v1/tokens", { method: "POST", body }),
  revokeToken: (tokenId: string) => request<void>(`/api/v1/tokens/${id(tokenId)}`, { method: "DELETE" }),

  notifications: (params: { unreadOnly?: boolean; page?: number; size?: number }) => request<NotificationList>(`/api/v1/notifications${query(params)}`),
  notificationsDue: () => request<NotificationItem[]>("/api/v1/notifications/due"),
  markDelivered: (ids: string[]) =>
    request<{ count: number }>("/api/v1/notifications/delivered", {
      method: "POST",
      body: { ids },
    }),
  markRead: (notificationId: string) => request<NotificationItem>(`/api/v1/notifications/${id(notificationId)}/read`, { method: "POST" }),
  dismissNotification: (notificationId: string) => request<void>(`/api/v1/notifications/${id(notificationId)}`, { method: "DELETE" }),
  dismissAllNotifications: () => request<{ count: number }>("/api/v1/notifications", { method: "DELETE" }),
  systemVersion: () => request<SystemVersion>("/api/v1/system/version"),
  updateName: (firstName: string, lastName: string) => request<Me>("/api/v1/me", { method: "PUT", body: { firstName, lastName } }),
  updateEmail: (email: string, currentPassword: string) => request<Me>("/api/v1/me/email", { method: "PUT", body: { email, currentPassword } }),
  updatePassword: (currentPassword: string, newPassword: string) =>
    request<TokenResponse>("/api/v1/me/password", { method: "PUT", body: { currentPassword, newPassword } }),
  recoverAccount: (body: { email: string; code: string; newPassword: string }) =>
    request<void>("/api/v1/auth/recover", { method: "POST", body, anonymous: true }),
  deleteAccount: (currentPassword: string) => request<void>("/api/v1/me/delete", { method: "POST", body: { currentPassword } }),
  storage: () => request<{ usedBytes: number; limitBytes: number }>("/api/v1/me/armazenamento"),
  exportData: (currentPassword: string) => postForBlob("/api/v1/me/exportar", { currentPassword }),
  contests: () => request<Contest[]>("/api/v1/contests"),
  createContest: (body: ContestInput) => request<Contest>("/api/v1/contests", { method: "POST", body }),
  updateContest: (contestId: string, body: ContestInput) => request<Contest>(`/api/v1/contests/${id(contestId)}`, { method: "PUT", body }),
  deleteContest: (contestId: string) => request<void>(`/api/v1/contests/${id(contestId)}`, { method: "DELETE" }),
  addContestWatch: (contestId: string, url: string) => request<Contest>(`/api/v1/contests/${id(contestId)}/watches`, { method: "POST", body: { url } }),
  deleteContestWatch: (contestId: string, watchId: string) => request<void>(`/api/v1/contests/${id(contestId)}/watches/${id(watchId)}`, { method: "DELETE" }),
  scanContest: (contestId: string) => request<unknown>(`/api/v1/contests/${id(contestId)}/scan`, { method: "POST", body: {} }),
  recoveryStatus: () => request<{ remaining: number }>("/api/v1/me/recovery-codes"),
  newRecoveryCodes: (currentPassword: string) => request<{ codes: string[] }>("/api/v1/me/recovery-codes", { method: "POST", body: { currentPassword } }),
  currencyRates: () => request<{ base: string; updatedAt: string; rates: Record<string, number> }>("/api/v1/currency/rates"),
  markAllRead: () =>
    request<{ count: number }>("/api/v1/notifications/read-all", {
      method: "POST",
    }),
  snooze: (notificationId: string, minutes: number) =>
    request<NotificationItem>(`/api/v1/notifications/${id(notificationId)}/snooze`, { method: "POST", body: { minutes } }),
  testNotification: () => request<NotificationItem>("/api/v1/notifications/test", { method: "POST" }),
  notificationPreferences: () => request<PreferencesView>("/api/v1/notifications/preferences"),
  updateNotificationPreferences: (body: { settings?: NotificationSettings; preferences: NotificationPreference[] }) =>
    request<PreferencesView>("/api/v1/notifications/preferences", {
      method: "PUT",
      body,
    }),
};
