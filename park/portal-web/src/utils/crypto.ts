import { ecb } from '@noble/ciphers/aes.js';

// 与管理端 plus-ui 的 src/utils/crypto.ts 保持一致（AES/ECB/PKCS7，与后端接口加密对应）

const encoder = new TextEncoder();

const generateRandomString = (): string => {
  const array = new Uint8Array(32);
  crypto.getRandomValues(array);
  return Array.from(array, b => b.toString(16).padStart(2, '0'))
    .join('')
    .slice(0, 32);
};

const bytesToBase64 = (bytes: Uint8Array): string => {
  let binary = '';
  for (const byte of bytes) {
    binary += String.fromCharCode(byte);
  }
  return btoa(binary);
};

/** 随机生成 AES 密钥 */
export const generateAesKey = (): Uint8Array => encoder.encode(generateRandomString());

/** 字节转 base64 */
export const encryptBase64 = (bytes: Uint8Array): string => bytesToBase64(bytes);

/** 使用 AES 密钥加密字符串，返回 base64 */
export const encryptWithAes = (message: string, aesKey: Uint8Array): string => {
  const encrypted = ecb(aesKey).encrypt(encoder.encode(message));
  return bytesToBase64(encrypted);
};
