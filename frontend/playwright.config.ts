import { defineConfig } from '@playwright/test'

export default defineConfig({
  testDir: 'e2e',
  use: {
    channel: 'chrome', // the installed browser, so nothing has to be downloaded
    baseURL: process.env.URL ?? 'http://localhost:4200',
    screenshot: 'only-on-failure',
  },
})
