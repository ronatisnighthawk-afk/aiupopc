import ElementPlus from 'element-plus';
import zhCn from 'element-plus/es/locale/lang/zh-cn';
import 'element-plus/dist/index.css';
import { createApp } from 'vue';
import App from './App.vue';
import router from './router';
import { clearUser, loadUserInfo } from './store/user';
import './styles/main.css';
import { unauthorizedHook } from './utils/request';

unauthorizedHook.handler = () => clearUser();

const app = createApp(App);
app.use(ElementPlus, { locale: zhCn });
app.use(router);
loadUserInfo();
app.mount('#app');
