import { createFormHook } from "@tanstack/react-form";

import { FormContainer } from "@/components/form-components/FormContainer/FormContainer";
import {
  CheckboxGroupField,
  DateField,
  FileField,
  MonthDayField,
  NumberField,
  PasswordField,
  SelectField,
  TextField,
} from "@/components/form-components/InputFields/InputFields";
import { SubmitButton } from "@/components/form-components/SubmitButton/SubmitButton";
import { fieldContext, formContext } from "@/config/form-context";

export const { useAppForm } = createFormHook({
  fieldContext,
  formContext,
  fieldComponents: {
    TextField,
    PasswordField,
    DateField,
    MonthDayField,
    NumberField,
    FileField,
    SelectField,
    CheckboxGroupField,
  },
  formComponents: {
    FormContainer,
    SubmitButton,
  },
});
