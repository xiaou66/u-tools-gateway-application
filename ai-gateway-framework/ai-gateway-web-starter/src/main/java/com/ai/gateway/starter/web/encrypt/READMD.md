# EncryptResponse 解密说明（Browser TS / Node.js TS）

本文对应服务端实现：
- `AES/GCM/NoPadding`
- `nonce` 长度 `12` 字节
- 密文格式：`Base64(nonce || ciphertextAndTag)`
- 密钥封装：`RSA-OAEP(main=SHA-256, MGF1=SHA-256)`
- `data.key`：`Base64(RSA 加密后的 AES key)`
- `data.data`：`Base64(nonce || ciphertextAndTag)`

响应结构示例：

```json
{
  "code": 0,
  "data": {
    "data": "Base64...",
    "key": "Base64..."
  },
  "msg": "ok"
}
```

## 1. 客户端实时生成密钥并生成 `k`

适用场景：不预置 PEM 文件，前端/Node 启动时动态生成一对密钥。  
约束：服务端请求头 `k = Base64(SPKI DER)`，客户端私钥使用 `PKCS8 DER`。

### 1.1 浏览器 TypeScript（WebCrypto）

```ts
type KeyPairResult = {
  k: string; // 请求头 k = Base64(SPKI DER)
  publicKeySpkiBase64: string;
  privateKeyPkcs8Base64: string; // 本地保存用于解密
};

function bytesToB64(bytes: Uint8Array): string {
  let s = '';
  for (const b of bytes) s += String.fromCharCode(b);
  return btoa(s);
}

export async function generateKeyPairInBrowser(): Promise<KeyPairResult> {
  const keyPair = await crypto.subtle.generateKey(
    {
      name: 'RSA-OAEP',
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: 'SHA-256'
    },
    true,
    ['encrypt', 'decrypt']
  );

  const spki = new Uint8Array(await crypto.subtle.exportKey('spki', keyPair.publicKey));
  const pkcs8 = new Uint8Array(await crypto.subtle.exportKey('pkcs8', keyPair.privateKey));

  return {
    k: bytesToB64(spki),
    publicKeySpkiBase64: bytesToB64(spki),
    privateKeyPkcs8Base64: bytesToB64(pkcs8)
  };
}
```

### 1.2 Node.js TypeScript

```ts
import { generateKeyPairSync } from 'node:crypto';

type KeyPairResult = {
  k: string; // 请求头 k = Base64(SPKI DER)
  privateKeyPkcs8Base64: string;
};

export function generateKeyPairInNode(): KeyPairResult {
  const { publicKey, privateKey } = generateKeyPairSync('rsa', {
    modulusLength: 2048,
    publicExponent: 0x10001,
    publicKeyEncoding: { type: 'spki', format: 'der' },
    privateKeyEncoding: { type: 'pkcs8', format: 'der' }
  });

  return {
    k: publicKey.toString('base64'),
    privateKeyPkcs8Base64: privateKey.toString('base64')
  };
}
```

## 2. 浏览器 TypeScript（WebCrypto）

前提：
- 私钥为 `PKCS8 DER`，并转成 Base64 字符串（不带 PEM 头尾）

```ts
// browser-decrypt.ts
const textDecoder = new TextDecoder();

function b64ToBytes(b64: string): Uint8Array {
  return Uint8Array.from(atob(b64), c => c.charCodeAt(0));
}

async function importPrivateKeyPkcs8(privateKeyBase64: string): Promise<CryptoKey> {
  const keyBytes = b64ToBytes(privateKeyBase64);
  return crypto.subtle.importKey(
    'pkcs8',
    keyBytes,
    { name: 'RSA-OAEP', hash: 'SHA-256' },
    false,
    ['decrypt']
  );
}

export async function decryptEncryptResponseInBrowser<T>(params: {
  encryptedKeyBase64: string;
  encryptedDataBase64: string;
  privateKeyPkcs8Base64: string;
}): Promise<T> {
  const privateKey = await importPrivateKeyPkcs8(params.privateKeyPkcs8Base64);

  // 1) RSA-OAEP 解密 AES key
  const aesKeyRaw = await crypto.subtle.decrypt(
    { name: 'RSA-OAEP' },
    privateKey,
    b64ToBytes(params.encryptedKeyBase64)
  );

  const aesKey = await crypto.subtle.importKey(
    'raw',
    aesKeyRaw,
    { name: 'AES-GCM', length: 128 },
    false,
    ['decrypt']
  );

  // 2) 解析 nonce(12) + ciphertextAndTag
  const payload = b64ToBytes(params.encryptedDataBase64);
  const nonce = payload.slice(0, 12);
  const ciphertextAndTag = payload.slice(12);

  // 3) AES-GCM 解密
  const plainBuffer = await crypto.subtle.decrypt(
    { name: 'AES-GCM', iv: nonce, tagLength: 128 },
    aesKey,
    ciphertextAndTag
  );

  const plainText = textDecoder.decode(plainBuffer);
  return JSON.parse(plainText) as T;
}
```

## 3. Node.js TypeScript（WebCrypto）

前提：
- Node.js `>=18`（支持 `crypto.webcrypto`）
- 私钥为 `PKCS8 DER Base64`

```ts
// node-decrypt.ts
import { webcrypto } from 'node:crypto';

const subtle = webcrypto.subtle;
const textDecoder = new TextDecoder();

function b64ToBytes(b64: string): Uint8Array {
  return Uint8Array.from(Buffer.from(b64, 'base64'));
}

async function importPrivateKeyPkcs8(privateKeyBase64: string): Promise<CryptoKey> {
  const keyBytes = b64ToBytes(privateKeyBase64);
  return subtle.importKey(
    'pkcs8',
    keyBytes,
    { name: 'RSA-OAEP', hash: 'SHA-256' },
    false,
    ['decrypt']
  );
}

export async function decryptEncryptResponseInNode<T>(params: {
  encryptedKeyBase64: string;
  encryptedDataBase64: string;
  privateKeyPkcs8Base64: string;
}): Promise<T> {
  const privateKey = await importPrivateKeyPkcs8(params.privateKeyPkcs8Base64);

  // 1) RSA-OAEP 解密 AES key
  const aesKeyRaw = await subtle.decrypt(
    { name: 'RSA-OAEP' },
    privateKey,
    b64ToBytes(params.encryptedKeyBase64)
  );

  const aesKey = await subtle.importKey(
    'raw',
    aesKeyRaw,
    { name: 'AES-GCM', length: 128 },
    false,
    ['decrypt']
  );

  // 2) 解析 nonce(12) + ciphertextAndTag
  const payload = b64ToBytes(params.encryptedDataBase64);
  const nonce = payload.slice(0, 12);
  const ciphertextAndTag = payload.slice(12);

  // 3) AES-GCM 解密
  const plainBuffer = await subtle.decrypt(
    { name: 'AES-GCM', iv: nonce, tagLength: 128 },
    aesKey,
    ciphertextAndTag
  );

  const plainText = textDecoder.decode(plainBuffer);
  return JSON.parse(plainText) as T;
}
```

## 4. 使用示例

```ts
// code === 0 时才解密
async function handleResponse(resp: any, privateKeyPkcs8Base64: string) {
  if (resp.code !== 0 || !resp?.data?.data || !resp?.data?.key) {
    return resp;
  }

  const plainData = await decryptEncryptResponseInBrowser<any>({
    encryptedKeyBase64: resp.data.key,
    encryptedDataBase64: resp.data.data,
    privateKeyPkcs8Base64
  });

  return { ...resp, data: plainData };
}
```

## 5. 常见问题

- `OperationError`：通常是私钥格式不对（不是 PKCS8 DER）或 key/data 不匹配。
- `DataError`：通常是导入密钥参数不匹配（`RSA-OAEP + SHA-256` 未对齐）。
- GCM 解密失败：可能是密文被篡改，或 `nonce/tagLength` 不一致。

## 6. PEM 转换辅助（私钥 PKCS8 / 公钥 SPKI）

如果你拿到的是 PEM 文本，可先转为 DER 字节，再做 Base64 或直接导入。

### 5.1 浏览器 TypeScript

```ts
function pemToDerBytes(pem: string): Uint8Array {
  const base64 = pem
    .replace(/-----BEGIN [^-]+-----/g, '')
    .replace(/-----END [^-]+-----/g, '')
    .replace(/\s+/g, '');
  return Uint8Array.from(atob(base64), c => c.charCodeAt(0));
}

function pemToBase64Body(pem: string): string {
  return pem
    .replace(/-----BEGIN [^-]+-----/g, '')
    .replace(/-----END [^-]+-----/g, '')
    .replace(/\s+/g, '');
}
```

说明：
- 私钥必须是 `-----BEGIN PRIVATE KEY-----`（PKCS8）。
- 公钥必须是 `-----BEGIN PUBLIC KEY-----`（SPKI）。

### 5.2 Node.js TypeScript

```ts
function pemToDerBuffer(pem: string): Buffer {
  const base64 = pem
    .replace(/-----BEGIN [^-]+-----/g, '')
    .replace(/-----END [^-]+-----/g, '')
    .replace(/\s+/g, '');
  return Buffer.from(base64, 'base64');
}

function pemToBase64Body(pem: string): string {
  return pem
    .replace(/-----BEGIN [^-]+-----/g, '')
    .replace(/-----END [^-]+-----/g, '')
    .replace(/\s+/g, '');
}
```

说明：
- 服务端请求头 `k` 需要 `Base64(SPKI DER)`，可直接用 `pemToBase64Body(publicKeyPem)`。
- 浏览器解密私钥需要 `Base64(PKCS8 DER)`，可直接用 `pemToBase64Body(privateKeyPem)`。

## 7. 生成请求头 `k` 的 TypeScript 工具

`k` 的定义：`Base64(SPKI DER RSA 公钥)`。

### 6.1 浏览器 TS（公钥 PEM -> k）

```ts
// 传入 -----BEGIN PUBLIC KEY----- ... -----END PUBLIC KEY-----
export function buildKFromPublicKeyPem(publicKeyPem: string): string {
  return publicKeyPem
    .replace(/-----BEGIN [^-]+-----/g, '')
    .replace(/-----END [^-]+-----/g, '')
    .replace(/\s+/g, '');
}
```

### 6.2 浏览器 TS（CryptoKey -> k）

```ts
// 已有 RSA 公钥 CryptoKey 时使用
export async function buildKFromCryptoKey(publicKey: CryptoKey): Promise<string> {
  const spki = await crypto.subtle.exportKey('spki', publicKey);
  const bytes = new Uint8Array(spki);
  let binary = '';
  for (const b of bytes) binary += String.fromCharCode(b);
  return btoa(binary);
}
```

### 6.3 Node.js TS（PEM -> k）

```ts
export function buildKFromPublicKeyPem(publicKeyPem: string): string {
  return publicKeyPem
    .replace(/-----BEGIN [^-]+-----/g, '')
    .replace(/-----END [^-]+-----/g, '')
    .replace(/\s+/g, '');
}
```

### 6.4 使用示例

```ts
const k = buildKFromPublicKeyPem(publicKeyPem);

await fetch('/api/xxx', {
  method: 'GET',
  headers: {
    k
  }
});
```
