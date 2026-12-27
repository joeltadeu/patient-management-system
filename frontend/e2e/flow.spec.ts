import { expect, test } from '@playwright/test'
import type { Browser, Page } from '@playwright/test'

const unique = Date.now()
const LOGIN_READY = 'The login is up to date.'
const PASSWORD = 'Browser@1234!'
const doctor = { lastName: `Doctor${unique}`, email: `doctor-${unique}@example.com` }
const patient = { lastName: `Patient${unique}`, email: `patient-${unique}@example.com` }
const newEmail = `new-${patient.email}`

async function logIn(browser: Browser, email: string, password: string) {
  const page = await (await browser.newContext()).newPage()
  page.on('dialog', (dialog) => dialog.accept())
  await page.goto('/login')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Log in' }).click()
  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible()
  return page
}
const logInAdmin = (browser: Browser) => logIn(browser, 'admin@pms.ie', 'Admin@1234!')

async function fillPerson(page: Page, person: typeof doctor) {
  await page.getByLabel('First name').fill('Test')
  await page.getByLabel('Last name').fill(person.lastName)
  await page.getByLabel('Email').fill(person.email)
  await page.getByLabel(/^First password/).fill(PASSWORD)
}

/** Types the name, and waits until the search has found it. */
async function chooseDoctor(page: Page, number: string) {
  await page.getByLabel('Doctor').fill(`Dr. Test ${doctor.lastName}, Cardiology`)
  await expect(page.locator('[name=doctorId]')).toHaveValue(number)
}

/** The number at the end of an address such as /doctors/12. */
const numberOf = (page: Page) => new URL(page.url()).pathname.split('/').at(-1)!

test('an administrator, a patient and a doctor use the whole application', async ({ browser }) => {
  const admin = await logInAdmin(browser)

  await admin.getByRole('link', { name: 'Doctors' }).click()
  await admin.getByRole('link', { name: 'Add a doctor' }).click()
  await fillPerson(admin, doctor)
  await admin.getByLabel('Speciality').selectOption('Cardiology')
  await admin.getByLabel('Department').fill('Heart')
  await admin.getByLabel('Phone').fill('01 555 0100')
  await admin.getByRole('button', { name: 'Add doctor' }).click()
  await expect(admin.getByText('The doctor is added')).toBeVisible()
  await expect(admin.getByText(LOGIN_READY)).toBeVisible()
  const doctorNumber = numberOf(admin)

  await admin.getByRole('link', { name: 'Patients' }).click()
  await admin.getByRole('link', { name: 'Add a patient' }).click()
  await fillPerson(admin, patient)
  await admin.getByLabel('Date of birth').fill('1980-01-31')
  await admin.getByLabel('Address').fill('1 Main Street, Dublin')
  await admin.getByRole('button', { name: 'Add patient' }).click()
  await expect(admin.getByText('The patient is added')).toBeVisible()
  await expect(admin.getByText(LOGIN_READY)).toBeVisible()
  const patientNumber = numberOf(admin)

  // the new patient logs in and books with the new doctor
  const visitor = await logIn(browser, patient.email, PASSWORD)
  await expect(visitor.getByText('No appointments found.')).toBeVisible()
  await visitor.getByRole('link', { name: 'Book an appointment' }).click()
  await visitor.getByLabel('Title').fill('Knee pain')
  await chooseDoctor(visitor, doctorNumber)
  await visitor.getByLabel('Date and time').fill('2099-05-04T10:30')
  await visitor.getByRole('button', { name: 'Book' }).click()
  await expect(visitor.getByText('The appointment is saved.')).toBeVisible()

  await visitor.getByRole('link', { name: 'Change' }).click()
  await visitor.getByLabel('Type').selectOption('Follow-up')
  await visitor.getByRole('button', { name: 'Save' }).click()
  await expect(visitor.getByText('Follow-up')).toBeVisible()

  // the doctor sees who comes
  const physician = await logIn(browser, doctor.email, PASSWORD)
  await expect(physician.getByRole('heading', { name: 'Knee pain' })).toBeVisible()
  await expect(physician.getByText(`Follow-up for Test ${patient.lastName}`)).toBeVisible()

  await visitor.getByRole('button', { name: 'Cancel appointment' }).click()
  await visitor.getByLabel('Why is it cancelled?').fill('I feel better')
  await visitor.getByRole('button', { name: 'Confirm the cancellation' }).click()
  await expect(visitor.getByText('I feel better')).toBeVisible()

  await visitor.getByRole('link', { name: 'My details' }).click()
  await visitor.getByLabel('Address').fill('2 Main Street, Dublin')
  await visitor.getByLabel(/^Email/).fill(newEmail)
  await visitor.getByRole('button', { name: 'Save' }).click()
  await expect(visitor.getByText('The details are saved.')).toBeVisible()

  // the new email is also the login, a moment later
  await expect(visitor.getByText(LOGIN_READY)).toBeVisible()
  await visitor.getByRole('button', { name: 'Log out' }).click()
  await visitor.getByLabel('Email').fill(newEmail)
  await visitor.getByLabel('Password').fill(PASSWORD)
  await visitor.getByRole('button', { name: 'Log in' }).click()
  await expect(visitor.getByText(newEmail)).toBeVisible()

  // the doctor changes only their own details
  await physician.getByRole('link', { name: 'My details' }).click()
  await expect(physician.getByRole('heading', { name: `Dr. Test ${doctor.lastName}` })).toBeVisible()
  await physician.getByLabel('Phone').fill('01 555 0199')
  await physician.getByRole('button', { name: 'Save' }).click()
  await expect(physician.getByText('The details are saved.')).toBeVisible()
  await physician.goto('/patients')
  await expect(physician.getByText('Your account cannot open this page')).toBeVisible()

  // the administrator books for the patient, finds it with a filter, and deletes it
  await admin.getByRole('link', { name: 'Appointments' }).last().click()
  await admin.getByRole('link', { name: 'Book an appointment' }).click()
  await admin.getByLabel('Title').fill('Second visit')
  await chooseDoctor(admin, doctorNumber)
  await admin.getByLabel('Date and time').fill('2099-06-04T10:30')
  await admin.getByRole('button', { name: 'Book' }).click()
  await expect(admin.getByText('The appointment is saved.')).toBeVisible()
  await admin.getByRole('link', { name: 'Appointments' }).first().click()
  await chooseDoctor(admin, doctorNumber)
  await admin.getByLabel('Status').selectOption('Scheduled')
  await admin.getByRole('button', { name: 'Search' }).click()
  await expect(admin.getByText(`for Test ${patient.lastName}`)).toHaveCount(1)
  await admin.getByRole('link', { name: 'Second visit' }).click()
  await admin.getByRole('button', { name: 'Delete' }).click()
  await expect(admin.getByRole('heading', { name: 'Appointments' })).toBeVisible()

  // clean up: deleting a person also disables the login
  await admin.goto(`/patients/${patientNumber}`)
  await admin.getByRole('button', { name: 'Delete patient' }).click()
  await expect(admin.getByRole('heading', { name: 'Patients' })).toBeVisible()
  await admin.goto(`/doctors/${doctorNumber}`)
  await admin.getByRole('button', { name: 'Delete doctor' }).click()
  await expect(admin.getByRole('heading', { name: 'Doctors' })).toBeVisible()
  // the login is disabled a moment later, so it can still work the first time
  await expect(async () => {
    await visitor.getByRole('button', { name: 'Log out' }).click({ timeout: 2000 })
    await visitor.getByLabel('Email').fill(newEmail)
    await visitor.getByLabel('Password').fill(PASSWORD)
    await visitor.getByRole('button', { name: 'Log in' }).click()
    await expect(visitor.getByText('Invalid credentials')).toBeVisible({ timeout: 2000 })
  }).toPass({ timeout: 20_000 })
})

test('an administrator adds a login and disables it', async ({ browser }) => {
  const admin = await logInAdmin(browser)
  const email = `login-${unique}@example.com`
  const number = String(unique).slice(-9) // no patient has this number
  await admin.getByRole('link', { name: 'Logins' }).click()
  await admin.getByLabel('Role').selectOption('Patient')
  await admin.getByLabel('Patient number', { exact: true }).fill(number)
  await admin.getByLabel('Email').fill(email)
  await admin.getByLabel(/^Password/).fill(PASSWORD)
  await admin.getByRole('button', { name: 'Add login' }).click()
  await expect(admin.getByText(`${email} can log in now.`)).toBeVisible()
  await logIn(browser, email, PASSWORD)

  await admin.getByLabel('Whose login?').selectOption('Patient')
  await admin.getByLabel('Doctor or patient number').fill(number)
  await admin.getByRole('button', { name: 'Disable login' }).click()
  await expect(admin.getByText('it can no longer be used')).toBeVisible()
})
