import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { NoticeMessageQuery, NoticeMessageVO, NoticeSmsConfig, NoticeSmsQuery, NoticeSmsVO } from './types';

// 消息通知：站内消息、通知短信发送记录（含空跑）、测试短信

export function listNoticeMessage(query: NoticeMessageQuery): AxiosPromise<PageResult<NoticeMessageVO>> {
  return request({ url: '/portal/notify/message/list', method: 'get', params: query });
}

export function listNoticeSms(query: NoticeSmsQuery): AxiosPromise<PageResult<NoticeSmsVO>> {
  return request({ url: '/portal/notify/sms/list', method: 'get', params: query });
}

export function getNoticeSmsConfig(): AxiosPromise<NoticeSmsConfig> {
  return request({ url: '/portal/notify/sms/config', method: 'get' });
}

export function sendNoticeSmsTest(data: { phone: string; templateKey: string }): AxiosPromise<NoticeSmsVO> {
  return request({ url: '/portal/notify/sms/test', method: 'post', data });
}
