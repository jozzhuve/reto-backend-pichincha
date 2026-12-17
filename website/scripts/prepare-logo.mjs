import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';

// Archivo publicado en Wikimedia Commons con Banco Pichincha como autor y fuente pichincha.com.
// Se conserva sin modificaciones y se comprueba su identidad antes de incorporarlo al portal.
const source = 'https://upload.wikimedia.org/wikipedia/commons/1/16/Banco_Pichincha_logo.svg';
const expectedSha1 = '7af2ea5fd626831fe57547d6577fde4547d62a52';
const imageDirectory = new URL('../static/img/', import.meta.url);
const destination = new URL('banco-pichincha.svg', imageDirectory);

function verify(bytes) {
  const checksum = createHash('sha1').update(bytes).digest('hex');
  if (bytes.length !== 8007 || checksum !== expectedSha1) {
    throw new Error('El archivo del logotipo no coincide con la versión de referencia.');
  }
}

async function prepareLogo() {
  try {
    const existing = await readFile(destination);
    verify(existing);
    return;
  } catch (error) {
    if (error.code !== 'ENOENT') {
      throw error;
    }
  }

  const response = await fetch(source, {
    headers: { 'User-Agent': 'PichinchaTechnicalChallengeDocumentation/1.0 (local evaluation)' },
    signal: AbortSignal.timeout(30000),
  });
  if (!response.ok) {
    throw new Error('No se pudo obtener el logotipo: HTTP ' + response.status);
  }
  const bytes = Buffer.from(await response.arrayBuffer());
  verify(bytes);
  await mkdir(imageDirectory, { recursive: true });
  await writeFile(destination, bytes, { flag: 'wx' });
}

prepareLogo().catch(error => {
  console.error(error.message);
  process.exitCode = 1;
});
