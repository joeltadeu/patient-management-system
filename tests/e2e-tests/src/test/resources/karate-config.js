function fn() {
    let config = {};

    karate.configure('connectTimeout', 120000)
    karate.configure('readTimeout', 120000)
    karate.configure('headers', { 'Accept-Encoding': null })


    let env = karate.env ? karate.env : 'local';
    config.env = env

    // another address: -DgatewayUrl=http://localhost:19094
    config.gatewayHost = karate.properties['gatewayUrl'] || 'http://localhost:9094'
    config.patientHost = config.gatewayHost
    config.doctorHost = config.gatewayHost
    config.appointmentHost = config.gatewayHost
    config.authHost = config.gatewayHost

    console.log('Gateway URL: ', config.gatewayHost);

    config.config = read('classpath:com/pms/integration/features/_config.json')

    return config;
}