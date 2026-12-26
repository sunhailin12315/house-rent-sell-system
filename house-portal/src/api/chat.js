import request from './request'

/** 在线聊天 REST 接口（house-chat 模块存量；消息接收走 STOMP /ws） */
export const chatApi = {
  startConversation: (data) => request.post('/chat/conversation', data),
  conversationList: () => request.get('/chat/conversation/list'),
  messageList: (conversationId, params = {}) =>
    request.get('/chat/message/list', { params: { conversationId, ...params } }),
  send: (data) => request.post('/chat/message/send', data),
  recall: (data) => request.put('/chat/message/recall', data),
  hideConversation: (id) => request.put(`/chat/conversation/hide/${id}`),
  markRead: (conversationId) => request.put('/chat/message/read', { conversationId })
}