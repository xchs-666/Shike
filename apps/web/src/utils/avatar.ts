/**
 * 微信小程序图片组件不再接受 HTTP 图片。备案完成前本地后端是 HTTP 地址，
 * 小程序预览阶段先用应用 Logo 作为头像兜底；生产环境换成 HTTPS 后自动显示真实头像。
 */
export function resolveAvatarUrl(url: string | null | undefined): string {
  if (!url) {
    return '';
  }
  // #ifdef MP-WEIXIN
  if (/^http:\/\//i.test(url)) {
    return '/static/images/logo.png';
  }
  // #endif
  return url;
}
