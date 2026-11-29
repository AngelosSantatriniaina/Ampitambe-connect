import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import fr from './locales/fr.json'
import mg from './locales/mg.json'
import { initialLanguage } from '../stores/uiStore.js'

i18n.use(initReactI18next).init({
  resources: { fr: { translation: fr }, mg: { translation: mg } },
  lng: initialLanguage(),
  fallbackLng: 'fr',
  interpolation: { escapeValue: false },
})

export default i18n
