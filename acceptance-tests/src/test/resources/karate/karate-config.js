/** Configura pruebas locales deterministas de las APIs; el ejecutor genera las credenciales en memoria. */
function fn() {
  karate.configure('connectTimeout', 5000);
  karate.configure('readTimeout', 10000);
  return {
    experienceUrl: karate.properties['experienceUrl'],
    supportUrl: karate.properties['supportUrl'],
    username: karate.properties['username'],
    password: karate.properties['password'],
    otherActorToken: karate.properties['otherActorToken'],
    wrongAudienceToken: karate.properties['wrongAudienceToken']
  };
}
