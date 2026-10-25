import { JSEncrypt } from 'jsencrypt';

/** 使用后端的 RSA 公钥加密（与管理端一致） */
export const encrypt = (text: string) => {
  const encryptor = new JSEncrypt();
  encryptor.setPublicKey(import.meta.env.VITE_APP_RSA_PUBLIC_KEY);
  return encryptor.encrypt(text);
};
