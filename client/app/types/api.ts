/** Error body returned by the API (RFC 9457 ProblemDetail, SEC-08). */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  /** Extension members added by the server, such as a correlation id. */
  [extension: string]: unknown;
}
