Feature: What a patient and a doctor can do with their own login

  Background:
    * def created = callonce read('JourneySteps.feature@CreatePeople')
    * def doctor = created.doctor
    * def patient = created.patient
    * def patientAuth = created.patientAuth
    * def doctorAuth = created.doctorAuth
    * url gatewayHost
    * def appointment = read('data/appointment_request.json')
    * appointment.doctorId = doctor.id

  Scenario: A patient finds a doctor by name, without contact details
    Given path 'v1/doctors/names'
    And param pageSize = 100
    And param search = doctor.lastName + ' ' + doctor.firstName
    And header Authorization = patientAuth
    When method GET
    Then status 200
    And match response.content[*].id contains doctor.id
    And match each response.content == { id: '#number', firstName: '#string', lastName: '#string', title: '#string', speciality: '#string' }

    Given path 'v1/doctors'
    And header Authorization = patientAuth
    When method GET
    Then status 403

  Scenario: Specialities are listed, and a page has at most 100 items
    Given path 'v1/specialities'
    And header Authorization = patientAuth
    When method GET
    Then status 200
    And match each response == { id: '#number', name: '#string' }

    Given path 'v1/doctors/names'
    And param pageSize = 101
    And header Authorization = patientAuth
    When method GET
    Then status 400

  Scenario: A doctor is not booked twice, and sees only their own appointments
    * appointment.startTime = '2099-07-01T10:00:00'
    Given path 'v1/patients', patient.id, 'appointments'
    And header Authorization = patientAuth
    And request appointment
    When method POST
    Then status 201
    * def id = response.id

    * appointment.startTime = '2099-07-01T10:10:00'
    Given path 'v1/patients', patient.id, 'appointments'
    And header Authorization = patientAuth
    And request appointment
    When method POST
    Then status 409

    Given path 'v1/doctors', doctor.id, 'appointments'
    And header Authorization = doctorAuth
    When method GET
    Then status 200
    And match response.content[*].id contains id
    And match response.content[0].patient.lastName == patient.lastName
    And match response.content[0].patient.email == '#notpresent'

    Given path 'v1/doctors', doctor.id + 1, 'appointments'
    And header Authorization = doctorAuth
    When method GET
    Then status 403

  Scenario: A patient is not booked with two doctors at once
    * def other = call read('DoctorSteps.feature@CreateDoctor')
    * appointment.startTime = '2099-07-02T10:00:00'
    Given path 'v1/patients', patient.id, 'appointments'
    And header Authorization = patientAuth
    And request appointment
    When method POST
    Then status 201

    * appointment.doctorId = other.response.id
    * appointment.startTime = '2099-07-02T10:10:00'
    Given path 'v1/patients', patient.id, 'appointments'
    And header Authorization = patientAuth
    And request appointment
    When method POST
    Then status 409
    And match response.description contains 'patient already has'

  Scenario: An appointment cannot be in the past
    * appointment.startTime = '2020-01-01T10:00:00'
    Given path 'v1/patients', patient.id, 'appointments'
    And header Authorization = patientAuth
    And request appointment
    When method POST
    Then status 400

  Scenario: A refresh token works once, and not after a logout
    * def login = call read('JourneySteps.feature@LogIn') { email: '#(doctor.email)', password: '#(created.doctorPassword)' }
    Given path 'v1/auth/refresh'
    And request { refreshToken: '#(login.response.refreshToken)' }
    When method POST
    Then status 200
    * def next = response.refreshToken

    Given path 'v1/auth/logout'
    And request { refreshToken: '#(next)' }
    When method POST
    Then status 204

    Given path 'v1/auth/refresh'
    And request { refreshToken: '#(next)' }
    When method POST
    Then status 401

  Scenario: The login follows the email of the person
    * def person = call read('PatientSteps.feature@CreatePatient')
    * def newEmail = 'new.' + person.response.email
    * call read('PatientSteps.feature@UpdatePatient') ({ id: person.response.id, firstName: 'New', lastName: 'Email', email: newEmail })
    * call read('JourneySteps.feature@LoginSettles') ({ path: 'v1/patients/' + person.response.id, expected: 'UP_TO_DATE' })
    * call read('JourneySteps.feature@LogIn') ({ email: newEmail, password: person.req.initialPassword })
    Given path 'v1/auth/login'
    And request { email: '#(person.response.email)', password: '#(person.req.initialPassword)' }
    When method POST
    Then status 401
    * call read('PatientSteps.feature@DeletePatient') ({ id: person.response.id })

  Scenario: A login with a taken email fails, works once it is corrected, and frees its email in the end
    # a patient with the email of the doctor: two services, so only the login finds out
    * def person = call read('PatientSteps.feature@CreatePatientWithParams') ({ firstName: 'Same', lastName: 'Email', email: doctor.email })
    * def id = person.response.id
    * def path = 'v1/patients/' + id
    * def failed = call read('JourneySteps.feature@LoginSettles') ({ path: path, expected: 'FAILED' })
    * match failed.response.error contains doctor.email

    Given path path, 'login/retry'
    And header Authorization = patientAuth
    When method POST
    Then status 403

    * def email = 'corrected.' + java.util.UUID.randomUUID() + '@example.com'
    * call read('PatientSteps.feature@UpdatePatient') ({ id: id, firstName: 'New', lastName: 'Email', email: email })
    * call read('JourneySteps.feature@LoginSettles') ({ path: path, expected: 'UP_TO_DATE' })
    * call read('JourneySteps.feature@LogIn') ({ email: email, password: person.req.initialPassword })

    * call read('PatientSteps.feature@DeletePatient') ({ id: id })
    * def next = call read('PatientSteps.feature@CreatePatientWithParams') ({ firstName: 'Next', lastName: 'Person', email: email })
    * call read('JourneySteps.feature@LoginSettles') ({ path: 'v1/patients/' + next.response.id, expected: 'UP_TO_DATE' })
    * call read('PatientSteps.feature@DeletePatient') ({ id: next.response.id })

  Scenario: After five wrong passwords the login has to wait
    * def email = 'nobody.' + java.util.UUID.randomUUID() + '@example.com'
    * def attempt = function(i){ return { email: email, password: 'wrong', expected: i < 5 ? 401 : 429 } }
    * def attempts = karate.repeat(6, attempt)
    * call read('JourneySteps.feature@FailToLogIn') attempts
