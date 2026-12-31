import { useId, type InputHTMLAttributes } from "react";

interface TextFieldProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string;
}

export function TextField({ label, className = "", ...props }: TextFieldProps) {
  const id = useId();
  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
        {label}
      </label>
      <input
        id={id}
        className={
          "block w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-sm " +
          "focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/30 " +
          "dark:border-gray-700 dark:bg-gray-950 dark:text-gray-100"
        }
        {...props}
      />
    </div>
  );
}
