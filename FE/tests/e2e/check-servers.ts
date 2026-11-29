import http from 'http';

let isBackendUp: boolean | null = null;

export async function checkBackend(): Promise<boolean> {
  if (isBackendUp !== null) return isBackendUp;
  return new Promise((resolve) => {
    const req = http.get('http://localhost:8080/ping', (res) => {
      isBackendUp = res.statusCode !== undefined && res.statusCode < 500;
      resolve(isBackendUp);
    });
    req.on('error', (err) => {
      console.error('checkBackend Error:', err);
      resolve(false);
    });
    req.setTimeout(5000, () => {
      console.error('checkBackend Timeout');
      req.destroy();
      resolve(false);
    });
  });
}
