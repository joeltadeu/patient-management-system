Feature: Journey Step Definitions

  @CreatePeople
  @ignore
  Scenario: Create a doctor and a patient, and log both in
    * def createdDoctor = call read('DoctorSteps.feature@CreateDoctor')
    * def createdPatient = call read('PatientSteps.feature@CreatePatient')
    * def doctor = createdDoctor.response
    * def patient = createdPatient.response
    * call read('JourneySteps.feature@LoginSettles') ({ path: 'v1/doctors/' + doctor.id, expected: 'UP_TO_DATE' })
    * call read('JourneySteps.feature@LoginSettles') ({ path: 'v1/patients/' + patient.id, expected: 'UP_TO_DATE' })
    * def doctorPassword = createdDoctor.req.initialPassword
    * def doctorLogin = call read('JourneySteps.feature@LogIn') ({ email: doctor.email, password: doctorPassword })
    * def patientLogin = call read('JourneySteps.feature@LogIn') ({ email: patient.email, password: createdPatient.req.initialPassword })
    * def doctorAuth = 'Bearer ' + doctorLogin.response.accessToken
    * def patientAuth = 'Bearer ' + patientLogin.response.accessToken

  @LoginSettles
  @ignore
  Scenario: Wait until the login has the last change, or it failed
    * def admin = call read('Auth.feature')
    * configure retry = { count: 20, interval: 500 }
    Given url gatewayHost + '/' + path + '/login'
    And header Authorization = 'Bearer ' + admin.accessToken
    And retry until responseStatus == 200 && response.status != 'PENDING'
    When method GET
    Then match response.status == expected

  @LogIn
  @ignore
  Scenario: Log in
    Given url authHost + config.uri.auth
    And request { email: '#(email)', password: '#(password)' }
    When method POST
    Then status 200

  @FailToLogIn
  @ignore
  Scenario: Fail to log in
    Given url authHost + config.uri.auth
    And request { email: '#(email)', password: '#(password)' }
    When method POST
    Then match responseStatus == expected
