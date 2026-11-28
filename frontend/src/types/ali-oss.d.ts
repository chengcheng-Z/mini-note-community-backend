declare module "ali-oss" {
  export default class OSS {
    constructor(options: Record<string, unknown>);

    multipartUpload(
      objectKey: string,
      file: File,
      options?: {
        checkpoint?: unknown;
        partSize?: number;
        progress?: (percent: number, checkpoint: unknown) => void;
      },
    ): Promise<unknown>;
  }
}
