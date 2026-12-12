// @material/material-color-utilities 0.4.0 的 ESM import 沒寫 ".js"，Node 解析不到：找不到相對路徑時補上 ".js" 再試一次。
export async function resolve(specifier, context, next) {
  try {
    return await next(specifier, context);
  } catch (e) {
    if (e.code === 'ERR_MODULE_NOT_FOUND' && /^\.\.?\//.test(specifier) && !specifier.endsWith('.js')) {
      return next(specifier + '.js', context);
    }
    throw e;
  }
}
