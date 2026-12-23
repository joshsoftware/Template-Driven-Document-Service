// Backend Rule values of the HTML step, in the order the Design step lists them
export const HTML_CHECK_RULE = Object.freeze({
  NOT_WELL_FORMED: 'NOT_WELL_FORMED',
  SCRIPT: 'SCRIPT',
  UNESCAPED_OUTPUT: 'UNESCAPED_OUTPUT',
  TEMPLATE_INCLUDE: 'TEMPLATE_INCLUDE',
  UNSAFE_EXPRESSION: 'UNSAFE_EXPRESSION',
  EXTERNAL_URL: 'EXTERNAL_URL',
  UNSAFE_DATA_URI: 'UNSAFE_DATA_URI',
});

export type HtmlCheckRule = (typeof HTML_CHECK_RULE)[keyof typeof HTML_CHECK_RULE];
