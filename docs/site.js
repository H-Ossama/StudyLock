const languageButton = document.querySelector('.language-toggle');
const themeButton = document.querySelector('#theme-toggle');
const goUpButton = document.querySelector('#go-up');
const translatable = document.querySelectorAll('[data-en][data-ar]');
const subjectChoices = [...document.querySelectorAll('.subject-choice')];
const subjectStatus = document.querySelector('#subject-status');
const screenStories = [...document.querySelectorAll('.screen-story')];
const screenImage = document.querySelector('#live-screen');
const screenCounter = document.querySelector('#screen-counter');
const screenName = document.querySelector('#screen-name');
const screenDots = [...document.querySelectorAll('.screen-dot')];
const screenDialog = document.querySelector('#screen-dialog');
const dialogImage = document.querySelector('#dialog-screen-image');
const dialogCaption = document.querySelector('#dialog-screen-caption');
let activeScreen = 0;

function updateThemeToggleLabel() {
  const dark = document.documentElement.dataset.theme === 'dark';
  const language = document.documentElement.lang === 'ar' ? 'Ar' : 'En';
  themeButton.setAttribute('aria-label', dark ? themeButton.dataset[`labelDark${language}`] : themeButton.dataset[`label${language}`]);
  themeButton.setAttribute('aria-pressed', String(dark));
}

function setTheme(theme) {
  const dark = theme === 'dark';
  document.documentElement.dataset.theme = dark ? 'dark' : 'light';
  document.documentElement.style.colorScheme = dark ? 'dark' : 'light';
  try { localStorage.setItem('studylock-site-theme', dark ? 'dark' : 'light'); } catch { /* Private browsing may block storage. */ }
  updateThemeToggleLabel();
}

function updateSubjectStatus() {
  if (!subjectStatus) return;
  const count = subjectChoices.filter((choice) => choice.checked).length;
  if (document.documentElement.lang === 'ar') {
    const arabicCount = new Intl.NumberFormat('ar').format(count);
    subjectStatus.textContent = count === 0
      ? `تم اختيار ${arabicCount} مواد — اختر مادة واحدة على الأقل للبدء.`
      : `تم اختيار ${arabicCount} مواد — يمكنك تغيير اختيارك لاحقًا من الإعدادات.`;
    return;
  }
  subjectStatus.textContent = count === 0
    ? '0 subjects selected — choose at least one to start.'
    : `${count} ${count === 1 ? 'subject' : 'subjects'} selected — change your choices in settings any time.`;
}

function updateScreenText() {
  const story = screenStories[activeScreen];
  if (!story) return;
  const language = document.documentElement.lang === 'ar' ? 'ar' : 'en';
  const localeSuffix = language === 'ar' ? 'Ar' : 'En';
  const title = story.dataset[`title${localeSuffix}`];
  const alt = story.dataset[`alt${localeSuffix}`];
  screenName.textContent = title;
  screenImage.alt = alt;
  screenCounter.textContent = `${String(activeScreen + 1).padStart(2, '0')} / ${String(screenStories.length).padStart(2, '0')}`;
  screenDots.forEach((dot, index) => {
    const selected = index === activeScreen;
    dot.classList.toggle('is-active', selected);
    dot.setAttribute('aria-current', selected ? 'step' : 'false');
  });
}

function setActiveScreen(index) {
  if (index === activeScreen || !screenStories[index]) return;
  activeScreen = index;
  const story = screenStories[index];
  screenImage.classList.add('is-changing');
  screenImage.src = story.dataset.image;
  screenStories.forEach((item, storyIndex) => item.classList.toggle('is-active', storyIndex === index));
  updateScreenText();
}

function setLanguage(language) {
  const arabic = language === 'ar';
  document.documentElement.lang = arabic ? 'ar' : 'en';
  document.documentElement.dir = arabic ? 'rtl' : 'ltr';
  translatable.forEach((element) => {
    const icon = [...element.children].find((child) => child.hasAttribute('aria-hidden'));
    element.innerHTML = element.dataset[arabic ? 'ar' : 'en'];
    if (icon) element.append(icon);
  });
  document.querySelectorAll('[data-label-en][data-label-ar]').forEach((element) => {
    element.setAttribute('aria-label', element.dataset[arabic ? 'labelAr' : 'labelEn']);
  });
  languageButton.textContent = arabic ? 'EN' : 'عربي';
  languageButton.setAttribute('aria-label', arabic ? 'Switch to English' : 'التبديل إلى العربية');
  languageButton.setAttribute('aria-pressed', String(arabic));
  try { localStorage.setItem('studylock-site-language', arabic ? 'ar' : 'en'); } catch { /* Private browsing may block storage. */ }
  updateSubjectStatus();
  updateThemeToggleLabel();
  updateScreenText();
}

let savedLanguage = 'en';
try { savedLanguage = localStorage.getItem('studylock-site-language') || localStorage.getItem('deutschlock-site-language') || 'en'; } catch { /* Keep English as the default. */ }
let savedTheme = 'light';
try { savedTheme = localStorage.getItem('studylock-site-theme') || 'light'; } catch { /* Keep the light theme as the default. */ }
setTheme(savedTheme);
setLanguage(savedLanguage);
languageButton.addEventListener('click', () => {
  setLanguage(document.documentElement.lang === 'ar' ? 'en' : 'ar');
});
themeButton.addEventListener('click', () => {
  setTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark');
});

function updateGoUpVisibility() {
  goUpButton.classList.toggle('is-visible', window.scrollY > window.innerHeight * 0.65);
}
window.addEventListener('scroll', updateGoUpVisibility, { passive: true });
window.addEventListener('resize', updateGoUpVisibility, { passive: true });
goUpButton.addEventListener('click', () => {
  window.scrollTo({ top: 0, behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' });
});
updateGoUpVisibility();

subjectChoices.forEach((choice) => choice.addEventListener('change', updateSubjectStatus));
screenImage.addEventListener('load', () => screenImage.classList.remove('is-changing'));
screenStories.forEach((story, index) => {
  const observer = new IntersectionObserver((entries) => {
    if (entries.some((entry) => entry.isIntersecting)) setActiveScreen(index);
  }, { rootMargin: '-42% 0px -42% 0px', threshold: 0 });
  observer.observe(story);
});

document.querySelectorAll('[data-screen-select]').forEach((control) => {
  control.addEventListener('click', () => {
    const index = Number(control.dataset.screenSelect);
    setActiveScreen(index);
    if (control.classList.contains('screen-dot')) {
      screenStories[index]?.scrollIntoView({ behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth', block: 'center' });
    }
  });
});

document.querySelector('#screen-expand').addEventListener('click', () => {
  const arabic = document.documentElement.lang === 'ar';
  dialogImage.src = 'screenshots/home.png';
  dialogImage.alt = arabic
    ? 'نظرة StudyLock اليومية على استخدام التطبيقات والحدود والتدريب'
    : 'StudyLock daily overview with app usage, limits, and study progress';
  dialogCaption.textContent = arabic ? 'اليوم، بنظرة واحدة' : 'Today, at a glance';
  screenDialog.showModal();
});
document.querySelector('#dialog-close').addEventListener('click', () => screenDialog.close());
screenDialog.addEventListener('click', (event) => {
  if (event.target === screenDialog) screenDialog.close();
});
