import { useI18n } from "../i18n/I18nContext";
import { AccountSection } from "./AccountSection";
import { PrivacySection } from "./PrivacySection";
import { EnvioAutomaticoSection } from "./EnvioAutomaticoSection";
import { NotificationSettingsSection } from "./NotificationSettingsSection";
import { TokensSection } from "./TokensSection";
import { TwoFactorSection } from "./TwoFactorSection";

export function SettingsPage() {
  const { t } = useI18n();
  return (
    <div className="page">
      <div className="page-header">
        <h1>{t("settings.title")}</h1>
      </div>
      <AccountSection />
      <TwoFactorSection />
      <PrivacySection />
      <EnvioAutomaticoSection />
      <NotificationSettingsSection />
      <TokensSection />
    </div>
  );
}
