// Backend ApiResponse envelope, the same for every endpoint
export interface ApiResponse<TData> {
  message: string;
  statusCode: number;
  data: TData;
}
